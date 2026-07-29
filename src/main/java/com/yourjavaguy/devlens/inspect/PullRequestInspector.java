package com.yourjavaguy.devlens.inspect;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.yourjavaguy.devlens.github.ChangedFile;
import com.yourjavaguy.devlens.github.PullRequestReader;
import com.yourjavaguy.devlens.github.PullRequestSnapshot;

@Service
public class PullRequestInspector {

    private static final Logger log = LoggerFactory.getLogger(PullRequestInspector.class);

    private final PullRequestReader reader;
    private final SpringSourceInspector sourceInspector;
    private final InspectProperties properties;

    public PullRequestInspector(PullRequestReader reader, SpringSourceInspector sourceInspector,
            InspectProperties properties) {
        this.reader = reader;
        this.sourceInspector = sourceInspector;
        this.properties = properties;
    }

    public StructuralFacts inspect(PullRequestSnapshot snapshot) {
        var javaSources = snapshot.javaSources();
        if (javaSources.size() > properties.maxSources()) {
            log.info("Pull request {}#{} changes {} Java sources; inspecting the first {}",
                    snapshot.repository().fullName(), snapshot.number(), javaSources.size(),
                    properties.maxSources());
            javaSources = javaSources.subList(0, properties.maxSources());
        }

        var headEndpoints = new LinkedHashMap<String, HttpEndpoint>();
        var baseEndpoints = new LinkedHashMap<String, HttpEndpoint>();
        var headEntities = new LinkedHashMap<String, PersistentEntity>();
        var baseEntities = new LinkedHashMap<String, PersistentEntity>();
        var headComponents = new ArrayList<SpringComponent>();
        var inspected = 0;
        var unparseable = 0;

        // Results are consumed in submission order so the graph and the diffs stay deterministic
        // regardless of which fetch finishes first.
        for (var pair : fetchInParallel(snapshot, javaSources)) {
            var head = pair.head();
            var base = pair.base();
            if (head.parsed() || base.parsed()) {
                inspected++;
            }
            else {
                unparseable++;
            }
            index(head.inspection(), headEndpoints, headEntities);
            index(base.inspection(), baseEndpoints, baseEntities);
            headComponents.addAll(head.inspection().components());
        }

        return new StructuralFacts(
                diffEndpoints(baseEndpoints, headEndpoints),
                diffEntities(baseEntities, headEntities),
                addedMigrations(snapshot),
                buildGraph(headComponents),
                inspected,
                unparseable);
    }

    private ComponentGraph buildGraph(List<SpringComponent> components) {
        if (components.isEmpty()) {
            return ComponentGraph.empty();
        }
        var nodes = new LinkedHashMap<String, ComponentRole>();
        components.forEach(component -> nodes.put(component.typeName(), component.role()));
        var edges = new ArrayList<ComponentGraph.Dependency>();
        for (var component : components) {
            for (var dependency : component.dependencies()) {
                nodes.putIfAbsent(dependency, ComponentRole.UNKNOWN);
                var edge = new ComponentGraph.Dependency(component.typeName(), dependency);
                if (!edges.contains(edge)) {
                    edges.add(edge);
                }
            }
        }
        return new ComponentGraph(Map.copyOf(nodes), List.copyOf(edges));
    }

    private List<InspectedFile> fetchInParallel(PullRequestSnapshot snapshot, List<ChangedFile> files) {
        if (files.isEmpty()) {
            return List.of();
        }
        var permits = new java.util.concurrent.Semaphore(properties.fetchConcurrency());
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = files.stream()
                    .map(file -> executor.submit(() -> {
                        permits.acquire();
                        try {
                            return new InspectedFile(
                                    inspectAt(snapshot, file.path(), snapshot.headSha(),
                                            file.status().existsAtHead()),
                                    inspectAt(snapshot, file.pathAtBase(), snapshot.baseSha(),
                                            file.status().existsAtBase()));
                        }
                        finally {
                            permits.release();
                        }
                    }))
                    .toList();
            var results = new ArrayList<InspectedFile>(futures.size());
            for (var future : futures) {
                results.add(awaitQuietly(future));
            }
            return results;
        }
    }

    private static InspectedFile awaitQuietly(java.util.concurrent.Future<InspectedFile> future) {
        try {
            return future.get();
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading sources", exception);
        }
        catch (java.util.concurrent.ExecutionException exception) {
            if (exception.getCause() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("Failed to read sources", exception.getCause());
        }
    }

    private InspectionAttempt inspectAt(PullRequestSnapshot snapshot, String path, String ref, boolean exists) {
        if (!exists) {
            return new InspectionAttempt(SourceInspection.EMPTY, true);
        }
        var source = reader.readSource(snapshot.repository(), path, ref);
        if (source.isEmpty()) {
            return new InspectionAttempt(SourceInspection.EMPTY, false);
        }
        var inspection = sourceInspector.inspect(source.get());
        return new InspectionAttempt(inspection, true);
    }

    private void index(SourceInspection inspection, Map<String, HttpEndpoint> endpoints,
            Map<String, PersistentEntity> entities) {
        inspection.endpoints().forEach(endpoint -> endpoints.putIfAbsent(endpoint.identity(), endpoint));
        entities.putAll(inspection.entities());
    }

    private List<EndpointChange> diffEndpoints(Map<String, HttpEndpoint> base, Map<String, HttpEndpoint> head) {
        var changes = new ArrayList<EndpointChange>();
        head.forEach((identity, endpoint) -> {
            var before = base.get(identity);
            if (before == null) {
                changes.add(EndpointChange.added(endpoint));
                return;
            }
            if (!before.handlerSignature().equals(endpoint.handlerSignature())
                    || !before.returnType().equals(endpoint.returnType())) {
                changes.add(EndpointChange.signatureChanged(before, endpoint));
            }
        });
        base.forEach((identity, endpoint) -> {
            if (!head.containsKey(identity)) {
                changes.add(EndpointChange.removed(endpoint));
            }
        });
        return List.copyOf(changes);
    }

    private List<EntityChange> diffEntities(Map<String, PersistentEntity> base, Map<String, PersistentEntity> head) {
        var changes = new ArrayList<EntityChange>();
        head.forEach((typeName, headEntity) -> {
            var baseEntity = base.get(typeName);
            if (baseEntity == null) {
                changes.add(new EntityChange(typeName, List.copyOf(headEntity.fieldTypes().keySet()),
                        List.of(), List.of()));
                return;
            }
            var added = new ArrayList<String>();
            var retyped = new ArrayList<String>();
            headEntity.fieldTypes().forEach((field, type) -> {
                var baseType = baseEntity.fieldTypes().get(field);
                if (baseType == null) {
                    added.add(field);
                }
                else if (!baseType.equals(type)) {
                    retyped.add("%s (%s → %s)".formatted(field, baseType, type));
                }
            });
            var removed = baseEntity.fieldTypes().keySet().stream()
                    .filter(field -> !headEntity.fieldTypes().containsKey(field))
                    .toList();
            var change = new EntityChange(typeName, List.copyOf(added), removed, List.copyOf(retyped));
            if (!change.isEmpty()) {
                changes.add(change);
            }
        });
        base.forEach((typeName, baseEntity) -> {
            if (!head.containsKey(typeName)) {
                changes.add(new EntityChange(typeName, List.of(),
                        List.copyOf(baseEntity.fieldTypes().keySet()), List.of()));
            }
        });
        return List.copyOf(changes);
    }

    private List<String> addedMigrations(PullRequestSnapshot snapshot) {
        return snapshot.flywayMigrations().stream()
                .filter(file -> file.status().existsAtHead())
                .map(ChangedFile::path)
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new))
                .stream()
                .toList();
    }

    private record InspectionAttempt(SourceInspection inspection, boolean parsed) {
    }

    private record InspectedFile(InspectionAttempt head, InspectionAttempt base) {
    }
}
