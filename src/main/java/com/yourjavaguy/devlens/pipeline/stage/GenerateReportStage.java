package com.yourjavaguy.devlens.pipeline.stage;

import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.pipeline.AnalysisContext;
import com.yourjavaguy.devlens.pipeline.PipelineStage;
import com.yourjavaguy.devlens.report.FileRanker;
import com.yourjavaguy.devlens.report.ReportGenerator;

@Component
class GenerateReportStage implements PipelineStage {

    private final FileRanker fileRanker;
    private final ReportGenerator reportGenerator;

    GenerateReportStage(FileRanker fileRanker, ReportGenerator reportGenerator) {
        this.fileRanker = fileRanker;
        this.reportGenerator = reportGenerator;
    }

    @Override
    public AnalysisStatus status() {
        return AnalysisStatus.REPORTING;
    }

    @Override
    public void run(AnalysisContext context) {
        var snapshot = context.snapshot();
        var ranked = fileRanker.rank(snapshot.changedFiles(), context.structuralFacts());
        context.setGeneratedReport(reportGenerator.generate(snapshot, context.structuralFacts(), ranked));
    }
}
