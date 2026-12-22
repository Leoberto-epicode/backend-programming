package com.pawledger.integration.weather;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.config.AppProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Loads an hourly forecast from Open-Meteo.
 *
 * <p>The response body is not logged.
 */
@Component
public class WeatherClient {

    private static final Logger log = LoggerFactory.getLogger(WeatherClient.class);

    private final RestClient restClient;
    private final OpenMeteoParser parser;
    private final AppProperties properties;

    /**
     * Creates the client.
     *
     * @param restClient weather HTTP client
     * @param parser response parser
     * @param properties application properties
     */
    public WeatherClient(
            @Qualifier("weatherRestClient") RestClient restClient,
            OpenMeteoParser parser,
            AppProperties properties
    ) {
        this.restClient = restClient;
        this.parser = parser;
        this.properties = properties;
    }

    /**
     * Loads the forecast for one clinic hour.
     *
     * @param latitude latitude
     * @param longitude longitude
     * @param at instant to match
     * @return snapshot
     */
    public WeatherSnapshot fetch(BigDecimal latitude, BigDecimal longitude, Instant at) {
        AppProperties.Weather weather = properties.weather();
        ZoneId zone = ZoneId.of(weather.timezone());
        LocalDate day = LocalDate.ofInstant(at, zone);
        try {
            String body = restClient.get()
                    .uri(builder -> builder
                            .path(weather.forecastPath())
                            .queryParam("latitude", latitude)
                            .queryParam("longitude", longitude)
                            .queryParam("hourly", weather.hourlyTemperatureField() + "," + weather.hourlyPrecipitationField())
                            .queryParam("timezone", weather.timezone())
                            .queryParam("temperature_unit", weather.temperatureUnit())
                            .queryParam("start_date", day)
                            .queryParam("end_date", day)
                            .build())
                    .retrieve()
                    .body(String.class);
            return parser.parse(body, at, zone, weather.hourlyTemperatureField(), weather.hourlyPrecipitationField());
        } catch (RestClientResponseException ex) {
            log.warn("event=weather_http_failed status={}", ex.getStatusCode().value());
            throw ApiException.unavailable(ErrorCode.WEATHER_UNAVAILABLE);
        } catch (IllegalArgumentException ex) {
            log.warn("event=weather_parse_failed exceptionType={}", ex.getClass().getName());
            throw ApiException.unavailable(ErrorCode.WEATHER_UNAVAILABLE);
        } catch (RuntimeException ex) {
            log.warn("event=weather_http_failed exceptionType={}", ex.getClass().getName());
            throw ApiException.unavailable(ErrorCode.WEATHER_UNAVAILABLE);
        }
    }
}
