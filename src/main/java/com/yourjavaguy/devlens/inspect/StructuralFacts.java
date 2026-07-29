package com.yourjavaguy.devlens.inspect;

import java.util.List;

public record StructuralFacts(
        List<EndpointChange> endpointChanges,
        List<EntityChange> entityChanges,
        List<String> addedMigrations,
        int inspectedSourceCount,
        int unparseableSourceCount) {

    public static StructuralFacts empty() {
        return new StructuralFacts(List.of(), List.of(), List.of(), 0, 0);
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
