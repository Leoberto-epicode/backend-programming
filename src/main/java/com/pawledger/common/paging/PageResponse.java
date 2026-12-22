package com.pawledger.common.paging;

import java.util.List;

/**
 * Page returned by list endpoints.
 *
 * @param items current page
 * @param page zero-based page index
 * @param size page size
 * @param totalItems total matching rows
 * @param totalPages total pages
 * @param <T> item type
 */
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages
) {
}
