package com.pawledger.integration.breed;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Loads a breed catalog body.
 *
 * <p>Response bodies are not logged.
 */
@Component
public final class BreedHttpClient {

    private static final Logger log = LoggerFactory.getLogger(BreedHttpClient.class);

    /**
     * Creates the client.
     */
    public BreedHttpClient() {
    }

    /**
     * Downloads one catalog.
     *
     * @param client HTTP client
     * @param path catalog path
     * @param provider provider code written to the log
     * @return response body
     */
    public String get(RestClient client, String path, String provider) {
        try {
            return client.get().uri(path).retrieve().body(String.class);
        } catch (RestClientResponseException ex) {
            log.warn("event=breed_http_failed provider={} status={}", provider, ex.getStatusCode().value());
            throw ApiException.unavailable(ErrorCode.BREED_CATALOG_UNAVAILABLE);
        } catch (RuntimeException ex) {
            log.warn("event=breed_http_failed provider={} exceptionType={}", provider, ex.getClass().getName());
            throw ApiException.unavailable(ErrorCode.BREED_CATALOG_UNAVAILABLE);
        }
    }
}
