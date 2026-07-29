package com.yourjavaguy.devlens.common;

import java.util.UUID;

import org.springframework.http.HttpStatus;

public class AnalysisNotFoundException extends DevLensException {

    public AnalysisNotFoundException(UUID analysisId) {
        super(HttpStatus.NOT_FOUND, "Analysis Not Found", "No analysis with id " + analysisId);
    }
}
