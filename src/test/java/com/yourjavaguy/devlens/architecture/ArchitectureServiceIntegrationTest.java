package com.yourjavaguy.devlens.architecture;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.common.ArchitectureNotFoundException;
import com.yourjavaguy.devlens.github.RepositoryArchiveReader;
import com.yourjavaguy.devlens.github.RepositoryCoordinates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import({ ArchitectureServiceIntegrationTest.StubArchive.class })
class ArchitectureServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private ArchitectureService architectureService;

    @Test
    void should_find_every_spring_component_in_the_repository() {
        var architecture = architectureService.build("Dancan254/wired", "main");

        assertThat(architecture.componentsByRole())
                .containsEntry("controller", 1)
                .containsEntry("service", 1)
                .containsEntry("repository", 1);
    }

    @Test
    void should_wire_the_controller_to_the_service_it_depends_on() {
        var architecture = architectureService.build("Dancan254/wired", "main");

        assertThat(architecture.diagram()).contains("JobController --> JobService");
    }

    @Test
    void should_ignore_test_sources_because_test_wiring_is_not_architecture() {
        var architecture = architectureService.build("Dancan254/wired", "main");

        assertThat(architecture.diagram()).doesNotContain("JobServiceTest");
    }

    @Test
    void should_count_only_the_production_sources_it_read() {
        var architecture = architectureService.build("Dancan254/wired", "main");

        assertThat(architecture.sourceCount()).isEqualTo(3);
    }

    @Test
    void should_return_the_cached_graph_without_downloading_again() {
        architectureService.build("Dancan254/wired", "main");

        var found = architectureService.find("Dancan254/wired", "main");

        assertThat(found.componentCount()).isPositive();
    }

    @Test
    void should_replace_the_stored_graph_when_built_twice_for_the_same_ref() {
        architectureService.build("Dancan254/wired", "main");
        architectureService.build("Dancan254/wired", "main");

        var found = architectureService.find("Dancan254/wired", "main");

        assertThat(found.sourceCount()).isEqualTo(3);
    }

    @Test
    void should_report_that_no_graph_has_been_built_yet() {
        assertThatThrownBy(() -> architectureService.find("Dancan254/never-built", "main"))
                .isInstanceOf(ArchitectureNotFoundException.class);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class StubArchive {

        @Bean
        @Primary
        RepositoryArchiveReader stubArchiveReader() {
            return new RepositoryArchiveReader(null, null) {
                @Override
                public Map<String, String> readProductionJavaSources(RepositoryCoordinates repository,
                        String ref) {
                    return readZip(sampleRepositoryZip());
                }
            };
        }
    }

    private static Map<String, String> readZip(byte[] zip) {
        var sources = new java.util.LinkedHashMap<String, String>();
        try (var in = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(zip))) {
            for (var entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                if (entry.isDirectory() || !entry.getName().endsWith(".java")
                        || entry.getName().contains("/src/test/")) {
                    continue;
                }
                sources.put(entry.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
        return sources;
    }

    private static byte[] sampleRepositoryZip() {
        var entries = Map.of(
                "wired-main/src/main/java/demo/JobController.java", """
                        package demo;

                        @RestController
                        class JobController {
                            JobController(JobService jobService) { }
                        }
                        """,
                "wired-main/src/main/java/demo/JobService.java", """
                        package demo;

                        @Service
                        class JobService {
                            JobService(JobRepository jobRepository) { }
                        }
                        """,
                "wired-main/src/main/java/demo/JobRepository.java", """
                        package demo;

                        interface JobRepository extends ListCrudRepository<Job, UUID> {
                        }
                        """,
                "wired-main/src/test/java/demo/JobServiceTest.java", """
                        package demo;

                        @Service
                        class JobServiceTest {
                        }
                        """);
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) {
            for (var entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
        return bytes.toByteArray();
    }
}
