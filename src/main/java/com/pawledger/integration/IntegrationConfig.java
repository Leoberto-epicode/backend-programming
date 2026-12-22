package com.pawledger.integration;

import com.pawledger.config.AppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * HTTP clients for the external breed and weather APIs.
 */
@Configuration
public class IntegrationConfig {

    /**
     * Creates the configuration.
     */
    public IntegrationConfig() {
    }

    /**
     * Returns the dog breed client.
     *
     * @param properties application properties
     * @param factory client factory
     * @return client
     */
    @Bean(name = "dogBreedClient")
    public RestClient dogBreedClient(AppProperties properties, RestClientFactory factory) {
        return factory.create(
                properties.breeds().dogBaseUrl(),
                properties.breeds().connectTimeoutMs(),
                properties.breeds().readTimeoutMs(),
                properties.http().userAgent()
        );
    }

    /**
     * Returns the cat breed client.
     *
     * @param properties application properties
     * @param factory client factory
     * @return client
     */
    @Bean(name = "catBreedClient")
    public RestClient catBreedClient(AppProperties properties, RestClientFactory factory) {
        return factory.create(
                properties.breeds().catBaseUrl(),
                properties.breeds().connectTimeoutMs(),
                properties.breeds().readTimeoutMs(),
                properties.http().userAgent()
        );
    }

    /**
     * Returns the weather client.
     *
     * @param properties application properties
     * @param factory client factory
     * @return client
     */
    @Bean(name = "weatherRestClient")
    public RestClient weatherRestClient(AppProperties properties, RestClientFactory factory) {
        return factory.create(
                properties.weather().baseUrl(),
                properties.weather().connectTimeoutMs(),
                properties.weather().readTimeoutMs(),
                properties.http().userAgent()
        );
    }
}
