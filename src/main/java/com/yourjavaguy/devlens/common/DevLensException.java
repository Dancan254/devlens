package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public abstract class DevLensException extends RuntimeException {

    private final HttpStatus status;
    private final String title;

    protected DevLensException(HttpStatus status, String title, String message) {
        super(message);
        this.status = status;
        this.title = title;
    }

    protected DevLensException(HttpStatus status, String title, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.title = title;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getTitle() {
        return title;
    }
}
