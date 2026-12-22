package com.pawledger.integration.weather;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawledger.common.error.ErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/**
 * Reads the hourly array returned by Open-Meteo.
 */
@Component
public final class OpenMeteoParser {

    private final ObjectMapper objectMapper;

    /**
     * Creates the parser.
     *
     * @param objectMapper JSON mapper
     */
    public OpenMeteoParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Finds the hour that matches the appointment.
     *
     * @param json response body
     * @param at appointment instant
     * @param zone timezone used by the provider
     * @param temperatureField hourly temperature field
     * @param precipitationField hourly precipitation field
     * @return snapshot
     */
    public WeatherSnapshot parse(
            String json,
            Instant at,
            ZoneId zone,
            String temperatureField,
            String precipitationField
    ) {
        try {
            JsonNode hourly = objectMapper.readTree(json).path("hourly");
            JsonNode times = hourly.path("time");
            JsonNode temperatures = hourly.path(temperatureField);
            JsonNode precipitation = hourly.path(precipitationField);
            if (!times.isArray() || times.isEmpty()) {
                throw new IllegalArgumentException(ErrorCode.WEATHER_UNAVAILABLE.code());
            }
            LocalDateTime target = LocalDateTime.ofInstant(at.truncatedTo(ChronoUnit.HOURS), zone);
            int chosen = indexOf(times, target);
            if (chosen < 0 || temperatures.get(chosen) == null || precipitation.get(chosen) == null) {
                throw new IllegalArgumentException(ErrorCode.WEATHER_UNAVAILABLE.code());
            }
            return new WeatherSnapshot(decimal(temperatures.get(chosen)), decimal(precipitation.get(chosen)));
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException(ErrorCode.WEATHER_UNAVAILABLE.code());
        }
    }

    private int indexOf(JsonNode times, LocalDateTime target) {
        for (int index = 0; index < times.size(); index++) {
            if (LocalDateTime.parse(times.get(index).asText()).equals(target)) {
                return index;
            }
        }
        return -1;
    }

    private BigDecimal decimal(JsonNode node) {
        if (node.isNumber()) {
            return node.decimalValue();
        }
        return new BigDecimal(node.asText());
    }
}
