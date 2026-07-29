package com.yourjavaguy.devlens.architecture;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "repository_architecture")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RepositoryArchitecture {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String repository;

    @Column(nullable = false, length = 64)
    private String ref;

    @Column(name = "graph_json", nullable = false, columnDefinition = "text")
    private String graphJson;

    @Column(name = "node_count", nullable = false)
    private int nodeCount;

    @Column(name = "edge_count", nullable = false)
    private int edgeCount;

    @Column(name = "source_count", nullable = false)
    private int sourceCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
