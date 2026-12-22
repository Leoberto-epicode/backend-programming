package com.pawledger.common.error;

/**
 * One field that failed validation.
 *
 * @param field API field name
 * @param code stable field error code
 */
public record FieldViolation(String field, ErrorCode code) {
}
