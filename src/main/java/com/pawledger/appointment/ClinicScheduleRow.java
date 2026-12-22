package com.pawledger.appointment;

import java.time.Instant;

/**
 * One row of a clinic schedule.
 *
 * @param id appointment id
 * @param startAt start
 * @param endAt end
 * @param status status
 * @param animalId animal id
 * @param animalName animal name
 * @param veterinarianId veterinarian id
 * @param clinicId clinic id
 */
public record ClinicScheduleRow(
        Long id,
        Instant startAt,
        Instant endAt,
        AppointmentStatus status,
        Long animalId,
        String animalName,
        Long veterinarianId,
        Long clinicId
) {
}
