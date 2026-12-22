package com.pawledger.user;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * User list filters.
 */
public final class UserSpecifications {

    private UserSpecifications() {
    }

    /**
     * Builds a filter for role and enabled state.
     *
     * @param role role, or null for every role
     * @param enabled enabled flag, or null for both states
     * @return specification
     */
    public static Specification<User> matching(RoleName role, Boolean enabled) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(builder.equal(root.join("roles").get("name"), role));
                query.distinct(true);
            }
            if (enabled != null) {
                predicates.add(builder.equal(root.get("enabled"), enabled));
            }
            if (predicates.isEmpty()) {
                return builder.conjunction();
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
