package com.yourjavaguy.devlens.common;

import java.util.UUID;

import org.springframework.http.HttpStatus;

public class AnalysisNotIndexableException extends DevLensException {

    public AnalysisNotIndexableException(UUID analysisId, String status) {
        super(HttpStatus.CONFLICT, "Analysis Not Indexable",
                "Analysis %s is %s; only a completed analysis can be re-indexed"
                        .formatted(analysisId, status));
    }
}
