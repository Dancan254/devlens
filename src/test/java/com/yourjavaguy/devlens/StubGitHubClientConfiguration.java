package com.yourjavaguy.devlens;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class StubGitHubClientConfiguration {

    public static final String BASE_SHA = RecordingGitHubClient.BASE_SHA;
    public static final String HEAD_SHA = RecordingGitHubClient.HEAD_SHA;
    public static final String CONTROLLER_PATH = RecordingGitHubClient.CONTROLLER_PATH;

    @Bean
    @Primary
    RecordingGitHubClient stubGitHubClient() {
        return new RecordingGitHubClient();
    }
}
