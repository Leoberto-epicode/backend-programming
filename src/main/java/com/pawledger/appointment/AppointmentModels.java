package com.pawledger.appointment;

import com.pawledger.integration.weather.WeatherRisk;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Appointment payloads.
 */
public final class AppointmentModels {

    private AppointmentModels() {
    }

    /**
     * Appointment booking.
     *
     * @param animalId animal id
     * @param veterinarianId veterinarian id
     * @param clinicId clinic id
     * @param startAt start
     * @param reasonCode reason code
     */
    public record CreateAppointmentRequest(
            Long animalId,
            Long veterinarianId,
            Long clinicId,
            Instant startAt,
            String reasonCode
    ) {
    }

    /**
     * Status change.
     *
     * @param status target status
     */
    public record UpdateAppointmentStatusRequest(AppointmentStatus status) {
    }

    /**
     * Appointment view.
     *
     * @param id identifier
     * @param animalId animal id
     * @param veterinarianId veterinarian id
     * @param clinicId clinic id
     * @param startAt start
     * @param endAt end
     * @param status status
     * @param reasonCode reason code
     * @param weatherRisk weather risk
     * @param temperatureCelsius temperature
     * @param precipitationProbability precipitation probability
     * @param createdAt creation instant
     */
    public record AppointmentResponse(
            Long id,
            Long animalId,
            Long veterinarianId,
            Long clinicId,
            Instant startAt,
            Instant endAt,
            AppointmentStatus status,
            String reasonCode,
            WeatherRisk weatherRisk,
            BigDecimal temperatureCelsius,
            BigDecimal precipitationProbability,
            Instant createdAt
    ) {
    }
}
