package com.pawledger.integration.weather;

/**
 * Weather risk stored on an appointment.
 */
public enum WeatherRisk {
    /** No configured threshold was reached. */
    NONE,
    /** Temperature reached the heat threshold. */
    HEAT,
    /** Temperature reached the cold threshold. */
    COLD,
    /** Precipitation reached the configured threshold. */
    PRECIPITATION,
    /** The forecast could not be loaded. Booking still proceeds. */
    UNAVAILABLE
}
