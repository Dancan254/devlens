package com.yourjavaguy.devlens.narration;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devlens.narration")
public record NarrationProperties(String outputDirectory, int maxWords) {

    public NarrationProperties {
        if (outputDirectory == null || outputDirectory.isBlank()) {
            outputDirectory = "storage/narration";
        }
        if (maxWords <= 0) {
            maxWords = 220;
        }
    }

    public Path directory() {
        return Path.of(outputDirectory);
    }
}
