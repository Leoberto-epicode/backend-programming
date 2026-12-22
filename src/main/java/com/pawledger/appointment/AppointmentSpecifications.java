package com.pawledger.appointment;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Appointment search filters.
 */
public final class AppointmentSpecifications {

    private AppointmentSpecifications() {
    }

    /**
     * Filters appointments by several optional dimensions inside a required range.
     *
     * @param status status, or null
     * @param veterinarianId veterinarian id, or null
     * @param clinicId clinic id, or null
     * @param animalId animal id, or null
     * @param ownerId animal owner id, or null
     * @param from range start
     * @param to range end
     * @return specification
     */
    public static Specification<Appointment> matching(
            AppointmentStatus status,
            Long veterinarianId,
            Long clinicId,
            Long animalId,
            Long ownerId,
            Instant from,
            Instant to
    ) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (veterinarianId != null) {
                predicates.add(builder.equal(root.get("veterinarian").get("id"), veterinarianId));
            }
            if (clinicId != null) {
                predicates.add(builder.equal(root.get("clinic").get("id"), clinicId));
            }
            if (animalId != null) {
                predicates.add(builder.equal(root.get("animal").get("id"), animalId));
            }
            if (ownerId != null) {
                predicates.add(builder.equal(root.get("animal").get("owner").get("id"), ownerId));
            }
            predicates.add(builder.greaterThanOrEqualTo(root.get("startAt"), from));
            predicates.add(builder.lessThan(root.get("startAt"), to));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
