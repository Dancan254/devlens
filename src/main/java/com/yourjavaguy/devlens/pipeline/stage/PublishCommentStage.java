package com.yourjavaguy.devlens.pipeline.stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.github.GitHubProperties;
import com.yourjavaguy.devlens.github.PullRequestCommenter;
import com.yourjavaguy.devlens.pipeline.AnalysisContext;
import com.yourjavaguy.devlens.pipeline.PipelineStage;
import com.yourjavaguy.devlens.report.ReportMarkdownRenderer;

@Component
class PublishCommentStage implements PipelineStage {

    private static final Logger log = LoggerFactory.getLogger(PublishCommentStage.class);

    private final PullRequestCommenter commenter;
    private final ReportMarkdownRenderer markdownRenderer;
    private final GitHubProperties properties;

    PublishCommentStage(PullRequestCommenter commenter, ReportMarkdownRenderer markdownRenderer,
            GitHubProperties properties) {
        this.commenter = commenter;
        this.markdownRenderer = markdownRenderer;
        this.properties = properties;
    }

    @Override
    public boolean isRequired() {
        return false;
    }

    @Override
    public AnalysisStatus status() {
        return AnalysisStatus.PUBLISHING;
    }

    @Override
    public void run(AnalysisContext context) {
        if (!context.isPublishRequested()) {
            return;
        }
        if (!properties.commentsEnabled()) {
            log.info("Comment publishing requested for {}#{} but devlens.github.comments-enabled is false",
                    context.repository().fullName(), context.pullRequestNumber());
            return;
        }
        var generated = context.generatedReport();
        var markdown = markdownRenderer.render(generated.report(), context.structuralFacts(),
                generated.coverage());
        context.setCommentUrl(commenter.publish(context.repository(), context.pullRequestNumber(), markdown));
    }
}
