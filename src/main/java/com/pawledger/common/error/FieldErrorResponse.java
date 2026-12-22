package com.pawledger.common.error;

/**
 * Field error returned to the client.
 *
 * @param field API field name
 * @param code stable field error code
 * @param message message resolved from the bundle, without the rejected value
 */
public record FieldErrorResponse(String field, String code, String message) {
}
