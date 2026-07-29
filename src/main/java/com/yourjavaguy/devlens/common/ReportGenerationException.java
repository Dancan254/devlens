package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public class ReportGenerationException extends DevLensException {

    public ReportGenerationException(String message, Throwable cause) {
        super(HttpStatus.BAD_GATEWAY, "Report Generation Failed", message, cause);
    }
}
