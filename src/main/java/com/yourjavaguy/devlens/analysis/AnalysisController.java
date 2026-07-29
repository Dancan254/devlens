package com.yourjavaguy.devlens.analysis;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.yourjavaguy.devlens.analysis.dto.AnalysisResponse;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/analyses")
class AnalysisController {

    private final AnalysisService analysisService;

    AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping
    ResponseEntity<AnalysisResponse> analyze(@Valid @RequestBody AnalyzePullRequestRequest request) {
        var response = analysisService.start(request);
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/analyses/" + response.id()))
                .body(response);
    }

    @GetMapping("/{id}")
    ResponseEntity<AnalysisResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(analysisService.findById(id));
    }

    @GetMapping
    ResponseEntity<List<AnalysisResponse>> findByRepository(@RequestParam String repository) {
        return ResponseEntity.ok(analysisService.findByRepository(repository));
    }

    @PostMapping("/{id}/reindex")
    ResponseEntity<AnalysisResponse> reindex(@PathVariable UUID id) {
        return ResponseEntity.ok(analysisService.reindex(id));
    }

    @PostMapping("/reindex")
    ResponseEntity<Map<String, Object>> reindexRepository(@RequestParam String repository) {
        var reindexed = analysisService.reindexRepository(repository);
        return ResponseEntity.ok(Map.of("repository", repository, "reindexed", reindexed));
    }
}
