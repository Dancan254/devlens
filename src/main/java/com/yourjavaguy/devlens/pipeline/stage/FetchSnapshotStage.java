package com.yourjavaguy.devlens.pipeline.stage;

import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.github.PullRequestReader;
import com.yourjavaguy.devlens.pipeline.AnalysisContext;
import com.yourjavaguy.devlens.pipeline.PipelineStage;

@Component
class FetchSnapshotStage implements PipelineStage {

    private final PullRequestReader reader;

    FetchSnapshotStage(PullRequestReader reader) {
        this.reader = reader;
    }

    @Override
    public AnalysisStatus status() {
        return AnalysisStatus.FETCHING;
    }

    @Override
    public void run(AnalysisContext context) {
        context.setSnapshot(reader.read(context.repository(), context.pullRequestNumber()));
    }
}
