package com.yourjavaguy.devlens.analysis;

import java.time.Instant;
import java.util.UUID;

import com.yourjavaguy.devlens.report.RiskLevel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "analysis")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Analysis {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String repository;

    @Column(name = "pull_request_number", nullable = false)
    private int pullRequestNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AnalysisStatus status;

    private String title;

    @Column(name = "base_sha")
    private String baseSha;

    @Column(name = "head_sha")
    private String headSha;

    @Column(columnDefinition = "text")
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(name = "deployment_risk", length = 16)
    private RiskLevel deploymentRisk;

    @Column(name = "risk_rationale", columnDefinition = "text")
    private String riskRationale;

    @Column(name = "report_json", columnDefinition = "text")
    private String reportJson;

    @Column(name = "structural_facts_json", columnDefinition = "text")
    private String structuralFactsJson;

    @Column(name = "coverage_json", columnDefinition = "text")
    private String coverageJson;

    @Column(name = "changed_file_count", nullable = false)
    private int changedFileCount;

    @Column(name = "included_file_count", nullable = false)
    private int includedFileCount;

    @Column(name = "dropped_file_count", nullable = false)
    private int droppedFileCount;

    @Column(name = "estimated_prompt_tokens", nullable = false)
    private int estimatedPromptTokens;

    @Column(name = "publish_comment", nullable = false)
    private boolean publishComment;

    @Column(name = "comment_url", length = 512)
    private String commentUrl;

    @Column(name = "narration_script", columnDefinition = "text")
    private String narrationScript;

    @Column(name = "narration_audio_path", length = 512)
    private String narrationAudioPath;

    @Column(columnDefinition = "text")
    private String warnings;

    @Column(name = "last_error", length = 1024)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}
