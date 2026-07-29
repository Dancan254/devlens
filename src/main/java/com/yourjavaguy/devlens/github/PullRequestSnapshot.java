package com.yourjavaguy.devlens.github;

import java.util.List;

public record PullRequestSnapshot(
        RepositoryCoordinates repository,
        int number,
        String title,
        String body,
        String baseSha,
        String headSha,
        List<ChangedFile> changedFiles,
        int totalChangedFiles) {

    public boolean isTruncated() {
        return totalChangedFiles > changedFiles.size();
    }

    public List<ChangedFile> javaSources() {
        return changedFiles.stream().filter(ChangedFile::isJavaSource).toList();
    }

    public List<ChangedFile> flywayMigrations() {
        return changedFiles.stream().filter(ChangedFile::isFlywayMigration).toList();
    }
}
