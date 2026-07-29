package com.yourjavaguy.devlens.architecture.dto;

import java.time.Instant;
import java.util.Map;

public record ArchitectureResponse(
        String repository,
        String ref,
        int sourceCount,
        int componentCount,
        int dependencyCount,
        Map<String, Integer> componentsByRole,
        String diagram,
        Instant builtAt) {
}
