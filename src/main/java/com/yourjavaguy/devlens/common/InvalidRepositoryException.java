package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public class InvalidRepositoryException extends DevLensException {

    public InvalidRepositoryException(String repository) {
        super(HttpStatus.BAD_REQUEST, "Invalid Repository",
                "Repository must be in owner/name form, got: " + repository);
    }
}
