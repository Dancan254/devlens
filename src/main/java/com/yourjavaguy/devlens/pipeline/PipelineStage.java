package com.yourjavaguy.devlens.pipeline;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;

public interface PipelineStage {

    AnalysisStatus status();

    void run(AnalysisContext context);
}
