package com.pawledger.common.time;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import java.time.Duration;
import java.time.Instant;

/**
 * Validates inclusive-exclusive timestamp ranges.
 */
public final class InstantRange {

    /**
     * Creates a range checker.
     */
    public InstantRange() {
    }

    /**
     * Requires a non-empty range that does not exceed the configured maximum.
     *
     * @param from range start, inclusive
     * @param to range end, exclusive
     * @param maxDays maximum length in 24-hour days
     */
    public void require(Instant from, Instant to, int maxDays) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw ApiException.badRequest(ErrorCode.INVALID_RANGE);
        }
        Duration span = Duration.between(from, to);
        if (span.compareTo(Duration.ofDays(maxDays)) > 0) {
            throw ApiException.badRequest(ErrorCode.INVALID_RANGE);
        }
    }
}
