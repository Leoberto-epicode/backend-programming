package com.pawledger.support;

import com.pawledger.config.AppProperties;
import java.math.BigDecimal;
import java.util.List;

/**
 * Builds the configuration used by unit tests.
 */
public final class TestProperties {

    private TestProperties() {
    }

    /**
     * Returns a valid property set.
     *
     * @return properties
     */
    public static AppProperties valid() {
        return new AppProperties(
                new AppProperties.Jwt("test-secret-test-secret-test-secret", "pawledger", "roles", 30, 7, 32, 30),
                new AppProperties.Security(4, "Authorization", "Bearer ", "Bearer", "SHA-256", 32),
                new AppProperties.Pagination(0, 20, 100, "ASC"),
                new AppProperties.Storage("target/test-images", 2_097_152, List.of("image/jpeg", "image/png", "image/webp")),
                new AppProperties.Billing("EUR", new BigDecimal("45.00"), "CONSULTATION", 99, new BigDecimal("10000.00")),
                new AppProperties.Appointments(30, 60, List.of("REQUESTED", "CONFIRMED")),
                new AppProperties.Weather(
                        "https://api.open-meteo.com",
                        "/v1/forecast",
                        2000,
                        3000,
                        "celsius",
                        "UTC",
                        "temperature_2m",
                        "precipitation_probability",
                        new BigDecimal("30"),
                        new BigDecimal("5"),
                        new BigDecimal("60")
                ),
                new AppProperties.Breeds(
                        "https://dog.ceo",
                        "/api/breeds/list/all",
                        "https://catfact.ninja",
                        "/breeds",
                        100,
                        "limit",
                        "page",
                        360,
                        2000,
                        3000
                ),
                new AppProperties.Animals(
                        new BigDecimal("200.00"),
                        List.of(
                                new AppProperties.SizeBand("SMALL", new BigDecimal("10.00")),
                                new AppProperties.SizeBand("MEDIUM", new BigDecimal("25.00")),
                                new AppProperties.SizeBand("LARGE", new BigDecimal("200.00"))
                        )
                ),
                new AppProperties.Reports(366),
                new AppProperties.Input(
                        12,
                        72,
                        true,
                        true,
                        true,
                        "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                        320,
                        80,
                        "^\\+[1-9][0-9]{7,14}$",
                        32,
                        "^[A-Z0-9_]{2,64}$",
                        64,
                        2000,
                        32,
                        120,
                        80,
                        80,
                        120,
                        64,
                        64,
                        80
                ),
                new AppProperties.Cors("http://localhost:3000", "GET,POST", "Authorization,Content-Type", 3600),
                new AppProperties.Bootstrap(false, "", "", "", "", ""),
                new AppProperties.Http("pawledger-backend", "X-Request-Id"),
                new AppProperties.Errors("en"),
                new AppProperties.Sorting(
                        sort("registeredAt", "registeredAt", "lastName", "id"),
                        sort("name", "name", "createdAt", "weightKg", "id"),
                        sort("name", "name", "breed", "weightKg", "createdAt", "id"),
                        sort("name", "name", "breed", "weightKg", "createdAt", "id"),
                        sort("name", "name", "species", "weightKg", "createdAt", "id"),
                        sort("name", "name", "city", "id"),
                        sort("startAt", "startAt", "status", "id"),
                        sort("issuedAt", "issuedAt", "status", "totalAmount", "id")
                )
        );
    }

    private static AppProperties.ResourceSort sort(String defaultField, String... allowed) {
        return new AppProperties.ResourceSort(defaultField, List.of(allowed));
    }
}
