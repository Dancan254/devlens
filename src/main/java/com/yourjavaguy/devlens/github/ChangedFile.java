package com.yourjavaguy.devlens.github;

public record ChangedFile(
        String path,
        String previousPath,
        ChangeStatus status,
        int additions,
        int deletions,
        String patch) {

    public static ChangedFile from(PullRequestFile file) {
        return new ChangedFile(
                file.filename(),
                file.previousFilename(),
                ChangeStatus.from(file.status()),
                file.additions(),
                file.deletions(),
                file.patch() == null ? "" : file.patch());
    }

    public boolean isJavaSource() {
        return path.endsWith(".java");
    }

    public boolean isFlywayMigration() {
        return path.contains("db/migration/") && path.endsWith(".sql");
    }

    public boolean isTest() {
        return path.contains("/src/test/") || path.startsWith("src/test/");
    }

    public int changedLines() {
        return additions + deletions;
    }

    public String pathAtBase() {
        return previousPath == null ? path : previousPath;
    }
}
