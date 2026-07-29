package com.yourjavaguy.devlens.pipeline.stage;

import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.memory.AnalysisMemory;
import com.yourjavaguy.devlens.pipeline.AnalysisContext;
import com.yourjavaguy.devlens.pipeline.PipelineStage;

@Component
class IndexAnalysisStage implements PipelineStage {

    private final AnalysisMemory analysisMemory;

    IndexAnalysisStage(AnalysisMemory analysisMemory) {
        this.analysisMemory = analysisMemory;
    }

    @Override
    public AnalysisStatus status() {
        return AnalysisStatus.INDEXING;
    }

    @Override
    public void run(AnalysisContext context) {
        analysisMemory.index(
                context.analysisId(),
                context.snapshot(),
                context.structuralFacts(),
                context.generatedReport().report());
    }
}
