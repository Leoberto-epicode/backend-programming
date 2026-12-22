package com.pawledger.integration;

import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Builds timeout-bound HTTP clients.
 */
@Component
public final class RestClientFactory {

    /**
     * Creates the factory.
     */
    public RestClientFactory() {
    }

    /**
     * Creates a client for one external origin.
     *
     * @param baseUrl origin without a trailing slash
     * @param connectTimeoutMs connect timeout
     * @param readTimeoutMs read timeout
     * @param userAgent outbound user agent
     * @return client
     */
    public RestClient create(String baseUrl, int connectTimeoutMs, int readTimeoutMs, String userAgent) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .build();
    }
}
