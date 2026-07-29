package com.yourjavaguy.devlens.diagram;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.yourjavaguy.devlens.inspect.ComponentGraph;
import com.yourjavaguy.devlens.inspect.ComponentRole;

import static org.assertj.core.api.Assertions.assertThat;

class MermaidRendererTest {

    private final MermaidRenderer renderer = new MermaidRenderer();

    @Test
    void should_render_nothing_when_the_graph_is_empty() {
        assertThat(renderer.render(ComponentGraph.empty())).isEmpty();
    }

    @Test
    void should_declare_every_node_with_its_role_style() {
        var graph = new ComponentGraph(
                Map.of("JobController", ComponentRole.CONTROLLER, "JobService", ComponentRole.SERVICE),
                List.of());

        var diagram = renderer.render(graph);

        assertThat(diagram)
                .contains("JobController[\"JobController\"]:::controller")
                .contains("JobService[\"JobService\"]:::service");
    }

    @Test
    void should_render_an_edge_for_each_dependency() {
        var graph = new ComponentGraph(
                Map.of("JobController", ComponentRole.CONTROLLER, "JobService", ComponentRole.SERVICE),
                List.of(new ComponentGraph.Dependency("JobController", "JobService")));

        var diagram = renderer.render(graph);

        assertThat(diagram).contains("JobController --> JobService");
    }

    @Test
    void should_emit_a_class_definition_for_every_role_present() {
        var graph = new ComponentGraph(
                Map.of("JobRepository", ComponentRole.REPOSITORY),
                List.of());

        var diagram = renderer.render(graph);

        assertThat(diagram).contains("classDef repository");
    }

    @Test
    void should_sanitise_identifiers_that_are_not_valid_mermaid_node_ids() {
        var graph = new ComponentGraph(
                Map.of("Outer.Inner", ComponentRole.SERVICE),
                List.of());

        var diagram = renderer.render(graph);

        assertThat(diagram).contains("Outer_Inner[\"Outer.Inner\"]");
    }

    @Test
    void should_start_with_a_flowchart_declaration_so_it_renders_on_github() {
        var graph = new ComponentGraph(Map.of("A", ComponentRole.SERVICE), List.of());

        assertThat(renderer.render(graph)).startsWith("flowchart TD");
    }
}
