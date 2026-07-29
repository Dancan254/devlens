package com.yourjavaguy.devlens.pipeline.stage;

import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.inspect.PullRequestInspector;
import com.yourjavaguy.devlens.pipeline.AnalysisContext;
import com.yourjavaguy.devlens.pipeline.PipelineStage;

@Component
class InspectSourcesStage implements PipelineStage {

    private final PullRequestInspector inspector;

    InspectSourcesStage(PullRequestInspector inspector) {
        this.inspector = inspector;
    }

    @Override
    public AnalysisStatus status() {
        return AnalysisStatus.INSPECTING;
    }

    @Override
    public void run(AnalysisContext context) {
        context.setStructuralFacts(inspector.inspect(context.snapshot()));
    }
}
