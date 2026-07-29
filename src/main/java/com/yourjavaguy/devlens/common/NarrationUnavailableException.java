package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public class NarrationUnavailableException extends DevLensException {

    public NarrationUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "Narration Unavailable", message);
    }

    public NarrationUnavailableException(String message, Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "Narration Unavailable", message, cause);
    }
}
