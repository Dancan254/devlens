package com.yourjavaguy.devlens.inspect;

import java.util.List;
import java.util.Map;

public record SourceInspection(
        List<HttpEndpoint> endpoints,
        Map<String, PersistentEntity> entities,
        List<SpringComponent> components) {

    static final SourceInspection EMPTY = new SourceInspection(List.of(), Map.of(), List.of());

    public boolean isEmpty() {
        return endpoints.isEmpty() && entities.isEmpty() && components.isEmpty();
    }
}
