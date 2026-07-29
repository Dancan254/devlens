package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public class ArchitectureNotFoundException extends DevLensException {

    public ArchitectureNotFoundException(String repository, String ref) {
        super(HttpStatus.NOT_FOUND, "Architecture Not Built",
                "No architecture graph for %s at %s; build one first".formatted(repository, ref));
    }
}
