package com.yourjavaguy.devlens.analysis;

public enum AnalysisStatus {

    PENDING,
    FETCHING,
    INSPECTING,
    REPORTING,
    INDEXING,
    PUBLISHING,
    COMPLETED,
    FAILED;

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED;
    }
}
