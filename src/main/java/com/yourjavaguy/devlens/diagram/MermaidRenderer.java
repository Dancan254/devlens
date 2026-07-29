package com.yourjavaguy.devlens.diagram;

import java.util.Comparator;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.inspect.ComponentGraph;
import com.yourjavaguy.devlens.inspect.ComponentRole;

@Component
public class MermaidRenderer {

    private static final Map<ComponentRole, String> STYLES = Map.of(
            ComponentRole.CONTROLLER, "fill:#f0196a,stroke:#12121f,color:#ffffff",
            ComponentRole.SERVICE, "fill:#2d6cdf,stroke:#12121f,color:#ffffff",
            ComponentRole.REPOSITORY, "fill:#1f9d55,stroke:#12121f,color:#ffffff",
            ComponentRole.ENTITY, "fill:#8b5cf6,stroke:#12121f,color:#ffffff",
            ComponentRole.CONFIGURATION, "fill:#6b7280,stroke:#12121f,color:#ffffff",
            ComponentRole.COMPONENT, "fill:#0f766e,stroke:#12121f,color:#ffffff",
            ComponentRole.UNKNOWN, "fill:#12121f,stroke:#6b7280,color:#c9c9d1,stroke-dasharray:4 3");

    public String render(ComponentGraph graph) {
        if (graph == null || graph.isEmpty()) {
            return "";
        }
        var diagram = new StringBuilder("flowchart TD\n");
        graph.nodes().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(node -> diagram.append("    %s[\"%s\"]:::%s%n"
                        .formatted(identifier(node.getKey()), node.getKey(), styleName(node.getValue()))));
        graph.edges().stream()
                .sorted(Comparator.comparing(ComponentGraph.Dependency::from)
                        .thenComparing(ComponentGraph.Dependency::to))
                .forEach(edge -> diagram.append("    %s --> %s%n"
                        .formatted(identifier(edge.from()), identifier(edge.to()))));
        graph.nodes().values().stream()
                .distinct()
                .sorted()
                .forEach(role -> diagram.append("    classDef %s %s%n"
                        .formatted(styleName(role), STYLES.get(role))));
        return diagram.toString();
    }

    private static String styleName(ComponentRole role) {
        return role.name().toLowerCase(java.util.Locale.ROOT);
    }

    private static String identifier(String typeName) {
        return typeName.replaceAll("[^A-Za-z0-9_]", "_");
    }
}
