package com.yourjavaguy.devlens.architecture;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.yourjavaguy.devlens.architecture.dto.ArchitectureResponse;

@RestController
@RequestMapping("/api/v1/architecture")
class ArchitectureController {

    private final ArchitectureService architectureService;

    ArchitectureController(ArchitectureService architectureService) {
        this.architectureService = architectureService;
    }

    @PostMapping
    ResponseEntity<ArchitectureResponse> build(@RequestParam String repository,
            @RequestParam(required = false) String ref) {
        return ResponseEntity.ok(architectureService.build(repository, ref));
    }

    @GetMapping
    ResponseEntity<ArchitectureResponse> find(@RequestParam String repository,
            @RequestParam(required = false) String ref) {
        return ResponseEntity.ok(architectureService.find(repository, ref));
    }
}
