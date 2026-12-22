package com.pawledger.web;

import java.net.URI;
import org.springframework.http.ResponseEntity;

/**
 * Builds common HTTP responses.
 */
public final class Responses {

    /**
     * Creates a response helper.
     */
    public Responses() {
    }

    /**
     * Returns a 201 response with a location under a collection path.
     *
     * @param collectionPath absolute collection path
     * @param id created identifier
     * @param body response body
     * @param <T> body type
     * @return created response
     */
    public <T> ResponseEntity<T> created(String collectionPath, long id, T body) {
        return ResponseEntity.created(URI.create(collectionPath + "/" + id)).body(body);
    }
}
