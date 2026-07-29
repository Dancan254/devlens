package com.yourjavaguy.devlens.inspect;

import java.util.List;
import java.util.Map;

public record ComponentGraph(Map<String, ComponentRole> nodes, List<Dependency> edges) {

    public static ComponentGraph empty() {
        return new ComponentGraph(Map.of(), List.of());
    }

    public boolean isEmpty() {
        return nodes.isEmpty();
    }

    public record Dependency(String from, String to) {
    }
}
