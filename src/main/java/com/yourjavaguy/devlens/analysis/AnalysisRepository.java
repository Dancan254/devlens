package com.yourjavaguy.devlens.analysis;

import java.util.List;
import java.util.UUID;

import org.springframework.data.repository.ListCrudRepository;

public interface AnalysisRepository extends ListCrudRepository<Analysis, UUID> {

    List<Analysis> findByStatusIn(List<AnalysisStatus> statuses);

    List<Analysis> findByRepositoryOrderByCreatedAtDesc(String repository);

    List<Analysis> findByRepositoryAndPullRequestNumberAndHeadSha(String repository, int pullRequestNumber,
            String headSha);
}
