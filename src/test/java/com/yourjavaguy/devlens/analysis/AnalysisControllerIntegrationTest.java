package com.yourjavaguy.devlens.analysis;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void should_reject_a_repository_that_is_not_in_owner_name_form() {
        var request = new AnalyzePullRequestRequest("not-a-repository", 1);

        var response = restTemplate.postForEntity("/api/v1/analyses", request, ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_reject_a_pull_request_number_below_one() {
        var request = new AnalyzePullRequestRequest("Dancan254/jobcrawler", 0);

        var response = restTemplate.postForEntity("/api/v1/analyses", request, ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_return_problem_detail_when_the_analysis_does_not_exist() {
        var response = restTemplate.getForEntity("/api/v1/analyses/" + UUID.randomUUID(), ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_carry_the_resource_title_on_the_problem_detail() {
        var response = restTemplate.getForEntity("/api/v1/analyses/" + UUID.randomUUID(), ProblemDetail.class);

        assertThat(response.getBody().getTitle()).isEqualTo("Analysis Not Found");
    }

    @Test
    void should_accept_a_request_that_omits_the_optional_publish_flag() {
        var headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        var body = """
                {"repository":"Dancan254/jobcrawler","pullRequestNumber":2}""";

        var response = restTemplate.postForEntity("/api/v1/analyses",
                new org.springframework.http.HttpEntity<>(body, headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    }
}
