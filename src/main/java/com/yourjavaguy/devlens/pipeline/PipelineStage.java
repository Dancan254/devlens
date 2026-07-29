package com.yourjavaguy.devlens.pipeline;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;

public interface PipelineStage {

    AnalysisStatus status();

    void run(AnalysisContext context);

    /**
     * A required stage produces the analysis; an optional one acts on it afterwards. Optional stages
     * are recorded as warnings when they fail rather than discarding a report that already succeeded.
     */
    default boolean isRequired() {
        return true;
    }
}
