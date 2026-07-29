package com.yourjavaguy.devlens.inspect;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devlens.inspect")
public record InspectProperties(int maxSources) {

    public InspectProperties {
        if (maxSources <= 0) {
            maxSources = 120;
        }
    }
}
