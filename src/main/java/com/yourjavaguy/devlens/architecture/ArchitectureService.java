package com.yourjavaguy.devlens.architecture;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourjavaguy.devlens.architecture.dto.ArchitectureResponse;
import com.yourjavaguy.devlens.common.ArchitectureNotFoundException;
import com.yourjavaguy.devlens.diagram.MermaidRenderer;
import com.yourjavaguy.devlens.github.RepositoryArchiveReader;
import com.yourjavaguy.devlens.github.RepositoryCoordinates;
import com.yourjavaguy.devlens.inspect.ComponentGraph;
import com.yourjavaguy.devlens.inspect.ComponentRole;
import com.yourjavaguy.devlens.inspect.SpringComponent;
import com.yourjavaguy.devlens.inspect.SpringSourceInspector;

import tools.jackson.databind.json.JsonMapper;

@Service
public class ArchitectureService {

    private final RepositoryArchiveReader archiveReader;
    private final SpringSourceInspector sourceInspector;
    private final RepositoryArchitectureRepository architectureRepository;
    private final MermaidRenderer mermaidRenderer;
    private final JsonMapper jsonMapper;

    public ArchitectureService(RepositoryArchiveReader archiveReader, SpringSourceInspector sourceInspector,
            RepositoryArchitectureRepository architectureRepository, MermaidRenderer mermaidRenderer,
            JsonMapper jsonMapper) {
        this.archiveReader = archiveReader;
        this.sourceInspector = sourceInspector;
        this.architectureRepository = architectureRepository;
        this.mermaidRenderer = mermaidRenderer;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public ArchitectureResponse build(String repository, String ref) {
        var coordinates = RepositoryCoordinates.parse(repository);
        var resolvedRef = ref == null || ref.isBlank() ? "HEAD" : ref;
        var sources = archiveReader.readProductionJavaSources(coordinates, resolvedRef);

        var components = new ArrayList<SpringComponent>();
        sources.values().forEach(source -> components.addAll(sourceInspector.inspect(source).components()));
        var graph = buildGraph(components);

        var existing = architectureRepository
                .findByRepositoryAndRef(coordinates.fullName(), resolvedRef)
                .orElseGet(() -> RepositoryArchitecture.builder()
                        .id(UUID.randomUUID())
                        .repository(coordinates.fullName())
                        .ref(resolvedRef)
                        .build());
        existing.setGraphJson(jsonMapper.writeValueAsString(graph));
        existing.setNodeCount(graph.nodes().size());
        existing.setEdgeCount(graph.edges().size());
        existing.setSourceCount(sources.size());
        existing.setCreatedAt(Instant.now());
        architectureRepository.save(existing);

        return toResponse(existing, graph);
    }

    @Transactional(readOnly = true)
    public ArchitectureResponse find(String repository, String ref) {
        var coordinates = RepositoryCoordinates.parse(repository);
        var resolvedRef = ref == null || ref.isBlank() ? "HEAD" : ref;
        var stored = architectureRepository.findByRepositoryAndRef(coordinates.fullName(), resolvedRef)
                .orElseThrow(() -> new ArchitectureNotFoundException(coordinates.fullName(), resolvedRef));
        return toResponse(stored, jsonMapper.readValue(stored.getGraphJson(), ComponentGraph.class));
    }

    private ArchitectureResponse toResponse(RepositoryArchitecture stored, ComponentGraph graph) {
        return new ArchitectureResponse(
                stored.getRepository(),
                stored.getRef(),
                stored.getSourceCount(),
                graph.nodes().size(),
                graph.edges().size(),
                countByRole(graph),
                mermaidRenderer.render(graph),
                stored.getCreatedAt());
    }

    private static Map<String, Integer> countByRole(ComponentGraph graph) {
        return graph.nodes().values().stream()
                .collect(Collectors.groupingBy(
                        role -> role.name().toLowerCase(java.util.Locale.ROOT),
                        java.util.TreeMap::new,
                        Collectors.summingInt(role -> 1)));
    }

    private static ComponentGraph buildGraph(List<SpringComponent> components) {
        if (components.isEmpty()) {
            return ComponentGraph.empty();
        }
        var nodes = new LinkedHashMap<String, ComponentRole>();
        components.forEach(component -> nodes.put(component.typeName(), component.role()));
        var edges = new ArrayList<ComponentGraph.Dependency>();
        for (var component : components) {
            for (var dependency : component.dependencies()) {
                // A dependency on something outside the scanned sources still belongs on the graph,
                // but its role is genuinely unknown rather than assumed.
                nodes.putIfAbsent(dependency, ComponentRole.UNKNOWN);
                var edge = new ComponentGraph.Dependency(component.typeName(), dependency);
                if (!edges.contains(edge)) {
                    edges.add(edge);
                }
            }
        }
        return new ComponentGraph(Map.copyOf(nodes), List.copyOf(edges));
    }
}
