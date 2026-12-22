package com.pawledger.animal;

import com.pawledger.common.text.LikePatterns;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Animal search filters.
 */
public final class AnimalSpecifications {

    private AnimalSpecifications() {
    }

    /**
     * Filters the animal hierarchy by common fields.
     *
     * @param type concrete class, or null
     * @param ownerId owner id, or null
     * @param namePattern escaped LIKE pattern, or null
     * @param minWeight minimum weight, or null
     * @param maxWeight maximum weight, or null
     * @return specification
     */
    public static Specification<Animal> animals(
            Class<? extends Animal> type,
            Long ownerId,
            String namePattern,
            BigDecimal minWeight,
            BigDecimal maxWeight
    ) {
        return (root, query, builder) -> combine(
                builder,
                typePredicate(builder, root.type(), type),
                ownerPredicate(builder, root.get("owner").get("id"), ownerId),
                namePredicate(builder, root.get("name"), namePattern),
                minPredicate(builder, root.get("weightKg"), minWeight),
                maxPredicate(builder, root.get("weightKg"), maxWeight)
        );
    }

    /**
     * Filters dogs.
     *
     * @param ownerId owner id, or null
     * @param breed exact canonical breed, or null
     * @param namePattern escaped LIKE pattern, or null
     * @param minWeight minimum weight, or null
     * @param maxWeight maximum weight, or null
     * @return specification
     */
    public static Specification<Dog> dogs(
            Long ownerId,
            String breed,
            String namePattern,
            BigDecimal minWeight,
            BigDecimal maxWeight
    ) {
        return (root, query, builder) -> {
            Predicate breedPredicate = null;
            if (breed != null) {
                breedPredicate = builder.equal(builder.lower(root.get("breed")), breed.toLowerCase(java.util.Locale.ROOT));
            }
            return combine(
                    builder,
                    ownerPredicate(builder, root.get("owner").get("id"), ownerId),
                    breedPredicate,
                    namePredicate(builder, root.get("name"), namePattern),
                    minPredicate(builder, root.get("weightKg"), minWeight),
                    maxPredicate(builder, root.get("weightKg"), maxWeight)
            );
        };
    }

    /**
     * Filters cats.
     *
     * @param ownerId owner id, or null
     * @param breed exact canonical breed, or null
     * @param indoorOnly indoor flag, or null
     * @param namePattern escaped LIKE pattern, or null
     * @param minWeight minimum weight, or null
     * @param maxWeight maximum weight, or null
     * @return specification
     */
    public static Specification<Cat> cats(
            Long ownerId,
            String breed,
            Boolean indoorOnly,
            String namePattern,
            BigDecimal minWeight,
            BigDecimal maxWeight
    ) {
        return (root, query, builder) -> {
            Predicate breedPredicate = null;
            if (breed != null) {
                breedPredicate = builder.equal(builder.lower(root.get("breed")), breed.toLowerCase(java.util.Locale.ROOT));
            }
            Predicate indoor = null;
            if (indoorOnly != null) {
                indoor = builder.equal(root.get("indoorOnly"), indoorOnly);
            }
            return combine(
                    builder,
                    ownerPredicate(builder, root.get("owner").get("id"), ownerId),
                    breedPredicate,
                    indoor,
                    namePredicate(builder, root.get("name"), namePattern),
                    minPredicate(builder, root.get("weightKg"), minWeight),
                    maxPredicate(builder, root.get("weightKg"), maxWeight)
            );
        };
    }

    /**
     * Filters exotic pets.
     *
     * @param ownerId owner id, or null
     * @param speciesPattern escaped LIKE pattern, or null
     * @param namePattern escaped LIKE pattern, or null
     * @param minWeight minimum weight, or null
     * @param maxWeight maximum weight, or null
     * @return specification
     */
    public static Specification<ExoticPet> exotics(
            Long ownerId,
            String speciesPattern,
            String namePattern,
            BigDecimal minWeight,
            BigDecimal maxWeight
    ) {
        return (root, query, builder) -> combine(
                builder,
                ownerPredicate(builder, root.get("owner").get("id"), ownerId),
                namePredicate(builder, root.get("species"), speciesPattern),
                namePredicate(builder, root.get("name"), namePattern),
                minPredicate(builder, root.get("weightKg"), minWeight),
                maxPredicate(builder, root.get("weightKg"), maxWeight)
        );
    }

    /**
     * Builds a contains pattern.
     *
     * @param likePatterns pattern helper
     * @param value raw text
     * @return pattern, or null
     */
    public static String pattern(LikePatterns likePatterns, String value) {
        return likePatterns.contains(value);
    }

    private static Predicate typePredicate(
            jakarta.persistence.criteria.CriteriaBuilder builder,
            jakarta.persistence.criteria.Expression<?> typeExpression,
            Class<? extends Animal> type
    ) {
        if (type == null) {
            return null;
        }
        return builder.equal(typeExpression, type);
    }

    private static Predicate ownerPredicate(
            jakarta.persistence.criteria.CriteriaBuilder builder,
            jakarta.persistence.criteria.Expression<?> ownerId,
            Long id
    ) {
        if (id == null) {
            return null;
        }
        return builder.equal(ownerId, id);
    }

    private static Predicate namePredicate(
            jakarta.persistence.criteria.CriteriaBuilder builder,
            jakarta.persistence.criteria.Expression<String> field,
            String pattern
    ) {
        if (pattern == null) {
            return null;
        }
        return builder.like(builder.lower(field), pattern, '\\');
    }

    private static Predicate minPredicate(
            jakarta.persistence.criteria.CriteriaBuilder builder,
            jakarta.persistence.criteria.Expression<BigDecimal> field,
            BigDecimal minWeight
    ) {
        if (minWeight == null) {
            return null;
        }
        return builder.greaterThanOrEqualTo(field, minWeight);
    }

    private static Predicate maxPredicate(
            jakarta.persistence.criteria.CriteriaBuilder builder,
            jakarta.persistence.criteria.Expression<BigDecimal> field,
            BigDecimal maxWeight
    ) {
        if (maxWeight == null) {
            return null;
        }
        return builder.lessThanOrEqualTo(field, maxWeight);
    }

    private static Predicate combine(jakarta.persistence.criteria.CriteriaBuilder builder, Predicate... predicates) {
        List<Predicate> present = new ArrayList<>();
        for (Predicate predicate : predicates) {
            if (predicate != null) {
                present.add(predicate);
            }
        }
        if (present.isEmpty()) {
            return builder.conjunction();
        }
        return builder.and(present.toArray(Predicate[]::new));
    }
}
