package com.yourjavaguy.devlens.inspect;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SpringSourceInspectorTest {

    private final SpringSourceInspector inspector = new SpringSourceInspector();

    @Test
    void should_combine_class_and_method_paths_when_both_declare_a_mapping() {
        var source = """
                package demo;

                @RestController
                @RequestMapping("/api/v1/jobs")
                class JobController {

                    @GetMapping("/{id}")
                    ResponseEntity<JobResponse> findById(UUID id) { return null; }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.endpoints())
                .extracting(HttpEndpoint::identity)
                .containsExactly("GET /api/v1/jobs/{id}");
    }

    @Test
    void should_use_the_class_path_when_the_method_mapping_has_no_path() {
        var source = """
                package demo;

                @RestController
                @RequestMapping("/api/v1/jobs")
                class JobController {

                    @PostMapping
                    ResponseEntity<JobResponse> create(JobRequest request) { return null; }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.endpoints())
                .extracting(HttpEndpoint::identity)
                .containsExactly("POST /api/v1/jobs");
    }

    @Test
    void should_expand_every_path_when_the_mapping_declares_an_array() {
        var source = """
                package demo;

                @RestController
                class AliasController {

                    @GetMapping({"/health", "/healthz"})
                    String health() { return "ok"; }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.endpoints())
                .extracting(HttpEndpoint::identity)
                .containsExactlyInAnyOrder("GET /health", "GET /healthz");
    }

    @Test
    void should_read_the_verb_from_request_mapping_when_it_declares_a_method_attribute() {
        var source = """
                package demo;

                @RestController
                class LegacyController {

                    @RequestMapping(value = "/legacy", method = RequestMethod.DELETE)
                    void remove() { }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.endpoints())
                .extracting(HttpEndpoint::identity)
                .containsExactly("DELETE /legacy");
    }

    @Test
    void should_capture_the_handler_signature_so_changes_are_detectable() {
        var source = """
                package demo;

                @RestController
                class JobController {

                    @GetMapping("/jobs")
                    List<JobResponse> list(Pageable pageable, String filter) { return null; }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.endpoints())
                .singleElement()
                .extracting(HttpEndpoint::handlerSignature)
                .isEqualTo("list(Pageable, String)");
    }

    @Test
    void should_ignore_a_class_that_is_not_annotated_as_a_controller() {
        var source = """
                package demo;

                class JobService {

                    @GetMapping("/not-a-controller")
                    String stray() { return ""; }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.endpoints()).isEmpty();
    }

    @Test
    void should_extract_entity_fields_with_their_declared_types() {
        var source = """
                package demo;

                @Entity
                @Table(name = "jobs")
                class Job {
                    @Id
                    private UUID id;
                    private String title;
                    private Instant closesAt;
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.entities().get("Job").fieldTypes())
                .containsExactlyInAnyOrderEntriesOf(java.util.Map.of(
                        "id", "UUID",
                        "title", "String",
                        "closesAt", "Instant"));
    }

    @Test
    void should_read_the_table_name_when_the_entity_declares_one() {
        var source = """
                package demo;

                @Entity
                @Table(name = "job_postings")
                class Job {
                    @Id
                    private UUID id;
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.entities().get("Job").tableName()).isEqualTo("job_postings");
    }

    @Test
    void should_ignore_static_and_transient_fields_because_they_are_not_columns() {
        var source = """
                package demo;

                @Entity
                class Job {
                    private static final long serialVersionUID = 1L;
                    @Transient
                    private String cachedLabel;
                    private String title;
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.entities().get("Job").fieldTypes()).containsOnlyKeys("title");
    }

    @Test
    void should_return_empty_when_the_source_cannot_be_parsed() {
        var inspection = inspector.inspect("this is not java {{{");

        assertThat(inspection.isEmpty()).isTrue();
    }

    @Test
    void should_record_constructor_dependencies_as_the_component_graph_edges() {
        var source = """
                package demo;

                @Service
                class JobService {

                    private final JobRepository jobRepository;
                    private final NotificationGateway notificationGateway;

                    JobService(JobRepository jobRepository, NotificationGateway notificationGateway) {
                        this.jobRepository = jobRepository;
                        this.notificationGateway = notificationGateway;
                    }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.components()).singleElement()
                .extracting(SpringComponent::dependencies)
                .isEqualTo(java.util.List.of("JobRepository", "NotificationGateway"));
    }

    @Test
    void should_classify_a_spring_data_interface_as_a_repository() {
        var source = """
                package demo;

                interface JobRepository extends ListCrudRepository<Job, UUID> {
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.components()).singleElement()
                .extracting(SpringComponent::role)
                .isEqualTo(ComponentRole.REPOSITORY);
    }

    @Test
    void should_ignore_scalar_constructor_parameters_that_are_not_beans() {
        var source = """
                package demo;

                @Service
                class JobService {
                    JobService(JobRepository jobRepository, String apiKey, int retries) { }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.components()).singleElement()
                .extracting(SpringComponent::dependencies)
                .isEqualTo(java.util.List.of("JobRepository"));
    }

    @Test
    void should_not_treat_an_unannotated_plain_class_as_a_spring_component() {
        var source = """
                package demo;

                class PlainHelper {
                    PlainHelper(SomethingElse other) { }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.components()).isEmpty();
    }

    @Test
    void should_unwrap_an_object_provider_to_the_bean_it_defers() {
        var source = """
                package demo;

                @Component
                class JobTools {
                    JobTools(ObjectProvider<JobService> jobServiceProvider) { }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.components()).singleElement()
                .extracting(SpringComponent::dependencies)
                .isEqualTo(java.util.List.of("JobService"));
    }

    @Test
    void should_keep_the_raw_type_when_a_generic_has_several_arguments() {
        var source = """
                package demo;

                @Service
                class CacheService {
                    CacheService(Cache<JobKey, JobValue> cache) { }
                }
                """;

        var inspection = inspector.inspect(source);

        assertThat(inspection.components()).singleElement()
                .extracting(SpringComponent::dependencies)
                .isEqualTo(java.util.List.of("Cache"));
    }
}
