package com.pawledger.integration.weather;

import java.math.BigDecimal;

/**
 * Hourly forecast used to classify appointment risk.
 *
 * @param temperatureCelsius temperature in celsius
 * @param precipitationPercent precipitation probability in percent
 */
public record WeatherSnapshot(BigDecimal temperatureCelsius, BigDecimal precipitationPercent) {
}
