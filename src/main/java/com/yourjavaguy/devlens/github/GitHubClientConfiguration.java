package com.yourjavaguy.devlens.github;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import org.springframework.web.client.support.RestClientAdapter;

@Configuration(proxyBeanMethods = false)
class GitHubClientConfiguration {

    private static final Logger log = LoggerFactory.getLogger(GitHubClientConfiguration.class);

    @Bean
    RestClient gitHubRestClient(RestClient.Builder builder, GitHubProperties properties) {
        if (!properties.hasToken()) {
            log.warn("No devlens.github.token configured — the GitHub API allows only 60 unauthenticated "
                    + "requests per hour, which one analysis can exhaust");
        }
        var requestFactory = ClientHttpRequestFactoryBuilder.detect()
                .build(HttpClientSettings.defaults()
                        .withTimeouts(Duration.ofSeconds(10), properties.timeout()));
        var restClient = builder.clone()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader("X-GitHub-Api-Version", properties.apiVersion());
        if (properties.hasToken()) {
            restClient = restClient.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token());
        }
        return restClient.build();
    }

    @Bean
    GitHubClient gitHubClient(RestClient gitHubRestClient) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(gitHubRestClient))
                .build()
                .createClient(GitHubClient.class);
    }
}
