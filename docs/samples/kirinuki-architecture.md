# dashaun-ai/kirinuki — architecture

**Repository:** https://github.com/dashaun-ai/kirinuki
**Ref:** `main`

A pipeline-shaped codebase rather than a CRUD one. The `component` count dominates because each pipeline stage is a `@Component`, and the `unknown` nodes are dependencies that live outside the scanned sources — external clients and framework types.

---

**49 production sources → 30 components, 44 dependencies**

component 18 · controller 1 · entity 1 · repository 1 · service 3 · unknown 6

```mermaid
flowchart TD
    CandidateGenerationStage["CandidateGenerationStage"]:::component
    CandidateGenerator["CandidateGenerator"]:::component
    CandidateScoreClient["CandidateScoreClient"]:::component
    CandidateScorer["CandidateScorer"]:::component
    ChatClient_Builder["ChatClient.Builder"]:::unknown
    ClipRenderer["ClipRenderer"]:::component
    DownloadStage["DownloadStage"]:::component
    FfmpegClient["FfmpegClient"]:::component
    KirinukiPipelineProperties["KirinukiPipelineProperties"]:::unknown
    KirinukiStorageProperties["KirinukiStorageProperties"]:::unknown
    KirinukiYtDlpProperties["KirinukiYtDlpProperties"]:::unknown
    MediaPreparationStage["MediaPreparationStage"]:::component
    ObjectMapper["ObjectMapper"]:::unknown
    OpenTelemetry["OpenTelemetry"]:::unknown
    OpenTelemetryLogbackInstaller["OpenTelemetryLogbackInstaller"]:::component
    PipelineOrchestrator["PipelineOrchestrator"]:::service
    PipelineRecovery["PipelineRecovery"]:::component
    ProcessRunner["ProcessRunner"]:::component
    RenderClipsStage["RenderClipsStage"]:::component
    ScoreCandidatesStage["ScoreCandidatesStage"]:::component
    StorageService["StorageService"]:::service
    SubtitleWriter["SubtitleWriter"]:::component
    TranscriptReader["TranscriptReader"]:::component
    TranscriptionStage["TranscriptionStage"]:::component
    Video["Video"]:::entity
    VideoController["VideoController"]:::controller
    VideoRepository["VideoRepository"]:::repository
    VideoService["VideoService"]:::service
    WhisperClient["WhisperClient"]:::component
    YtDlpClient["YtDlpClient"]:::component
    CandidateGenerationStage --> CandidateGenerator
    CandidateGenerationStage --> StorageService
    CandidateGenerator --> KirinukiPipelineProperties
    CandidateGenerator --> ObjectMapper
    CandidateGenerator --> TranscriptReader
    CandidateScoreClient --> ChatClient_Builder
    CandidateScoreClient --> KirinukiPipelineProperties
    CandidateScorer --> CandidateScoreClient
    CandidateScorer --> KirinukiPipelineProperties
    CandidateScorer --> ObjectMapper
    ClipRenderer --> FfmpegClient
    ClipRenderer --> ObjectMapper
    ClipRenderer --> SubtitleWriter
    ClipRenderer --> TranscriptReader
    DownloadStage --> StorageService
    DownloadStage --> YtDlpClient
    FfmpegClient --> KirinukiPipelineProperties
    FfmpegClient --> ProcessRunner
    MediaPreparationStage --> FfmpegClient
    MediaPreparationStage --> StorageService
    OpenTelemetryLogbackInstaller --> OpenTelemetry
    PipelineOrchestrator --> StorageService
    PipelineOrchestrator --> VideoRepository
    PipelineRecovery --> PipelineOrchestrator
    PipelineRecovery --> VideoRepository
    RenderClipsStage --> ClipRenderer
    RenderClipsStage --> StorageService
    ScoreCandidatesStage --> CandidateScorer
    ScoreCandidatesStage --> StorageService
    StorageService --> KirinukiStorageProperties
    SubtitleWriter --> KirinukiPipelineProperties
    TranscriptReader --> ObjectMapper
    TranscriptionStage --> StorageService
    TranscriptionStage --> WhisperClient
    VideoController --> VideoService
    VideoService --> PipelineOrchestrator
    VideoService --> StorageService
    VideoService --> VideoRepository
    VideoService --> YtDlpClient
    WhisperClient --> KirinukiPipelineProperties
    WhisperClient --> ProcessRunner
    YtDlpClient --> KirinukiYtDlpProperties
    YtDlpClient --> ObjectMapper
    YtDlpClient --> ProcessRunner
    classDef controller fill:#f0196a,stroke:#12121f,color:#ffffff
    classDef service fill:#2d6cdf,stroke:#12121f,color:#ffffff
    classDef repository fill:#1f9d55,stroke:#12121f,color:#ffffff
    classDef entity fill:#8b5cf6,stroke:#12121f,color:#ffffff
    classDef component fill:#0f766e,stroke:#12121f,color:#ffffff
    classDef unknown fill:#12121f,stroke:#6b7280,color:#c9c9d1,stroke-dasharray:4 3
```
