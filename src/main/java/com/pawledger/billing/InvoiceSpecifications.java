package com.pawledger.billing;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Invoice search filters.
 */
public final class InvoiceSpecifications {

    private InvoiceSpecifications() {
    }

    /**
     * Filters invoices by status and owner inside a required range.
     *
     * @param status status, or null
     * @param ownerId owner id, or null
     * @param from range start
     * @param to range end
     * @return specification
     */
    public static Specification<Invoice> matching(InvoiceStatus status, Long ownerId, Instant from, Instant to) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (ownerId != null) {
                predicates.add(builder.equal(root.get("owner").get("id"), ownerId));
            }
            predicates.add(builder.greaterThanOrEqualTo(root.get("issuedAt"), from));
            predicates.add(builder.lessThan(root.get("issuedAt"), to));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
