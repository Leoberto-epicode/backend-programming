package com.pawledger.clinic;

import com.pawledger.integration.weather.WeatherRisk;
import java.math.BigDecimal;

/**
 * Clinic payloads.
 */
public final class ClinicModels {

    private ClinicModels() {
    }

    /**
     * Clinic registration.
     *
     * @param name name
     * @param city city
     * @param latitude latitude
     * @param longitude longitude
     * @param timezone timezone id
     */
    public record CreateClinicRequest(
            String name,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            String timezone
    ) {
    }

    /**
     * Clinic view.
     *
     * @param id identifier
     * @param name name
     * @param city city
     * @param latitude latitude
     * @param longitude longitude
     * @param timezone timezone id
     */
    public record ClinicResponse(
            Long id,
            String name,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            String timezone
    ) {
    }

    /**
     * Forecast preview.
     *
     * @param risk classified risk
     * @param temperatureCelsius temperature
     * @param precipitationPercent precipitation probability
     */
    public record WeatherResponse(WeatherRisk risk, BigDecimal temperatureCelsius, BigDecimal precipitationPercent) {
    }
}
