package com.yourjavaguy.devlens.report;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.yourjavaguy.devlens.github.ChangeStatus;
import com.yourjavaguy.devlens.github.ChangedFile;
import com.yourjavaguy.devlens.inspect.ComponentGraph;
import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.inspect.EndpointChangeKind;
import com.yourjavaguy.devlens.inspect.EntityChange;
import com.yourjavaguy.devlens.inspect.StructuralFacts;

import static org.assertj.core.api.Assertions.assertThat;

class FileRankerTest {

    private static final StructuralFacts NO_FACTS = StructuralFacts.empty();

    private final FileRanker ranker = new FileRanker(new ReportProperties(1000, 400));

    @Test
    void should_rank_a_structurally_significant_controller_above_an_unrelated_source() {
        var facts = new StructuralFacts(
                List.of(new EndpointChange(EndpointChangeKind.ADDED, "GET", "/jobs", "JobController", "list()")),
                List.of(), List.of(), ComponentGraph.empty(), 1, 0);
        var files = List.of(
                changedFile("src/main/java/demo/HelperService.java", patchOfLines(3)),
                changedFile("src/main/java/demo/JobController.java", patchOfLines(3)));

        var ranked = ranker.rank(files, facts);

        assertThat(ranked.coverage().includedPaths())
                .containsExactly("src/main/java/demo/JobController.java", "src/main/java/demo/HelperService.java");
    }

    @Test
    void should_rank_a_migration_above_ordinary_production_source() {
        var files = List.of(
                changedFile("src/main/java/demo/HelperService.java", patchOfLines(3)),
                changedFile("src/main/resources/db/migration/V3__add_region.sql", patchOfLines(3)));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().includedPaths())
                .containsExactly("src/main/resources/db/migration/V3__add_region.sql",
                        "src/main/java/demo/HelperService.java");
    }

    @Test
    void should_rank_tests_below_production_source_and_configuration() {
        var files = List.of(
                changedFile("src/test/java/demo/JobServiceTest.java", patchOfLines(3)),
                changedFile("pom.xml", patchOfLines(3)),
                changedFile("src/main/java/demo/JobService.java", patchOfLines(3)));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().includedPaths())
                .containsExactly("src/main/java/demo/JobService.java", "pom.xml",
                        "src/test/java/demo/JobServiceTest.java");
    }

    @Test
    void should_drop_the_files_that_do_not_fit_the_budget() {
        var ranker = new FileRanker(new ReportProperties(120, 400));
        var files = List.of(
                changedFile("src/main/java/demo/Big.java", patchOfLines(200)),
                changedFile("src/main/java/demo/Small.java", patchOfLines(1)));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().droppedPaths()).containsExactly("src/main/java/demo/Big.java");
    }

    @Test
    void should_still_include_a_smaller_file_after_dropping_one_that_did_not_fit() {
        var ranker = new FileRanker(new ReportProperties(120, 400));
        var files = List.of(
                changedFile("src/main/java/demo/Big.java", patchOfLines(200)),
                changedFile("src/main/java/demo/Small.java", patchOfLines(1)));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().includedPaths()).containsExactly("src/main/java/demo/Small.java");
    }

    @Test
    void should_truncate_a_patch_that_exceeds_the_per_file_line_limit() {
        var ranker = new FileRanker(new ReportProperties(100000, 10));
        var files = List.of(changedFile("src/main/java/demo/Big.java", patchOfLines(50)));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().truncatedPaths()).containsExactly("src/main/java/demo/Big.java");
    }

    @Test
    void should_report_incomplete_coverage_when_a_file_was_dropped() {
        var ranker = new FileRanker(new ReportProperties(120, 400));
        var files = List.of(
                changedFile("src/main/java/demo/Big.java", patchOfLines(200)),
                changedFile("src/main/java/demo/Small.java", patchOfLines(1)));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().isComplete()).isFalse();
    }

    @Test
    void should_stay_within_the_token_budget() {
        var ranker = new FileRanker(new ReportProperties(500, 400));
        var files = List.of(
                changedFile("src/main/java/demo/A.java", patchOfLines(40)),
                changedFile("src/main/java/demo/B.java", patchOfLines(40)),
                changedFile("src/main/java/demo/C.java", patchOfLines(40)));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().estimatedTokens()).isLessThanOrEqualTo(500);
    }

    @Test
    void should_treat_a_file_with_no_patch_as_dropped_because_the_model_never_saw_it() {
        var files = List.of(changedFile("assets/logo.png", ""));

        var ranked = ranker.rank(files, NO_FACTS);

        assertThat(ranked.coverage().droppedPaths()).containsExactly("assets/logo.png");
    }

    @Test
    void should_rank_an_entity_named_in_the_facts_as_structurally_significant() {
        var facts = new StructuralFacts(List.of(),
                List.of(new EntityChange("JobListing", List.of("region"), List.of(), List.of())),
                List.of(), ComponentGraph.empty(), 1, 0);
        var files = List.of(
                changedFile("src/main/java/demo/ZebraService.java", patchOfLines(3)),
                changedFile("src/main/java/demo/JobListing.java", patchOfLines(3)));

        var ranked = ranker.rank(files, facts);

        assertThat(ranked.coverage().includedPaths()).first()
                .isEqualTo("src/main/java/demo/JobListing.java");
    }

    private static ChangedFile changedFile(String path, String patch) {
        return new ChangedFile(path, null, ChangeStatus.MODIFIED, 1, 1, patch);
    }

    private static String patchOfLines(int lines) {
        return java.util.stream.IntStream.range(0, lines)
                .mapToObj(index -> "+    var line" + index + " = compute(index);")
                .reduce((left, right) -> left + "\n" + right)
                .orElse("");
    }
}
