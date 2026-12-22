package com.pawledger.common.paging;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Builds page requests from allow-listed sort fields.
 */
public final class PageRequestFactory {

    /**
     * Creates a factory.
     */
    public PageRequestFactory() {
    }

    /**
     * Creates a page request, applying configured defaults and rejecting unknown sorts.
     *
     * @param page requested page, or null for the default
     * @param size requested size, or null for the default
     * @param defaultPage configured default page
     * @param defaultSize configured default size
     * @param maxSize configured maximum size
     * @param sort requested sort field, or null for the default
     * @param direction requested direction, or null for the default
     * @param allowedSorts allow-listed property names
     * @param defaultSort configured default property
     * @param defaultDirection configured default direction name
     * @return page request
     */
    public Pageable create(
            Integer page,
            Integer size,
            int defaultPage,
            int defaultSize,
            int maxSize,
            String sort,
            String direction,
            Set<String> allowedSorts,
            String defaultSort,
            String defaultDirection
    ) {
        int resolvedPage = page == null ? defaultPage : page;
        int resolvedSize = size == null ? defaultSize : size;
        if (resolvedPage < 0 || resolvedSize < 1 || resolvedSize > maxSize) {
            throw ApiException.badRequest(ErrorCode.INVALID_PAGE);
        }
        String resolvedSort = sort == null || sort.isBlank() ? defaultSort : sort;
        if (!allowedSorts.contains(resolvedSort)) {
            throw ApiException.badRequest(ErrorCode.UNSUPPORTED_SORT);
        }
        Sort.Direction resolvedDirection = directionOf(direction, defaultDirection);
        return PageRequest.of(resolvedPage, resolvedSize, Sort.by(resolvedDirection, resolvedSort));
    }

    /**
     * Resolves a sort direction name.
     *
     * @param direction requested direction, possibly null
     * @param defaultDirection configured default
     * @return sort direction
     */
    public Sort.Direction directionOf(String direction, String defaultDirection) {
        String raw = direction == null || direction.isBlank() ? defaultDirection : direction;
        if ("ASC".equalsIgnoreCase(raw)) {
            return Sort.Direction.ASC;
        }
        if ("DESC".equalsIgnoreCase(raw)) {
            return Sort.Direction.DESC;
        }
        throw ApiException.badRequest(ErrorCode.UNSUPPORTED_SORT);
    }
}
