package com.yourjavaguy.devlens.inspect;

import java.util.List;

public record StructuralFacts(
        List<EndpointChange> endpointChanges,
        List<EntityChange> entityChanges,
        List<String> addedMigrations,
        ComponentGraph componentGraph,
        int inspectedSourceCount,
        int unparseableSourceCount) {

    public StructuralFacts {
        componentGraph = componentGraph == null ? ComponentGraph.empty() : componentGraph;
    }

    public static StructuralFacts empty() {
        return new StructuralFacts(List.of(), List.of(), List.of(), ComponentGraph.empty(), 0, 0);
    }

    public boolean isEmpty() {
        return endpointChanges.isEmpty() && entityChanges.isEmpty() && addedMigrations.isEmpty();
    }

    public List<EndpointChange> breakingEndpointChanges() {
        return endpointChanges.stream().filter(change -> change.kind().isBreaking()).toList();
    }

    public boolean hasEntityChangeWithoutMigration() {
        return !entityChanges.isEmpty() && addedMigrations.isEmpty();
    }
}
