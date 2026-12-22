package com.pawledger.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.config.AppProperties;
import com.pawledger.support.TestProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ValidationTest {

    private final AppProperties properties = TestProperties.valid();
    private final PasswordPolicy policy = new PasswordPolicy();
    private final InputConstraints constraints = InputConstraints.from(properties, policy);
    private final ConfigurationGuard guard = new ConfigurationGuard(properties, constraints, policy, new TextNormalizer());

    @Test
    void checksPasswordClasses() {
        assertTrue(policy.containsUpper("A"));
        assertFalse(policy.containsUpper("a"));
        assertTrue(policy.containsLower("a"));
        assertFalse(policy.containsLower("A"));
        assertTrue(policy.containsDigit("1"));
        assertFalse(policy.containsDigit("a"));
        List<FieldViolation> violations = new ArrayList<>();
        policy.check("password", null, properties.input(), violations);
        policy.check("password", "short", properties.input(), violations);
        policy.check("password", "alllowercase1", properties.input(), violations);
        policy.check("password", "ALLUPPERCASE1", properties.input(), violations);
        policy.check("password", "NoDigitsHere", properties.input(), violations);
        policy.check("password", "ValidPassword1", properties.input(), violations);
        assertEquals(5, violations.size());
    }

    @Test
    void checksFieldConstraints() {
        List<FieldViolation> violations = new ArrayList<>();
        constraints.email("email", null, violations);
        constraints.email("email", "not-an-email", violations);
        constraints.email("email", "ada@example.com", violations);
        constraints.password("password", "ValidPassword1", violations);
        constraints.personName("firstName", null, violations);
        constraints.personName("firstName", "Ada", violations);
        constraints.phone("phone", "123", violations);
        constraints.phone("phone", "+351910000000", violations);
        constraints.code("reasonCode", "nope", violations);
        constraints.code("reasonCode", "CHECKUP", violations);
        constraints.freeText("summary", null, false, 10, violations);
        constraints.freeText("summary", "", true, 10, violations);
        constraints.freeText("summary", "ok", true, 10, violations);
        constraints.weight("weightKg", null, new BigDecimal("200"), violations);
        constraints.weight("weightKg", new BigDecimal("1.234"), new BigDecimal("200"), violations);
        constraints.weight("weightKg", new BigDecimal("12.50"), new BigDecimal("200"), violations);
        constraints.unitPrice("unitPrice", new BigDecimal("-1"), new BigDecimal("10"), violations);
        constraints.unitPrice("unitPrice", new BigDecimal("10.00"), new BigDecimal("10.00"), violations);
        constraints.quantity("quantity", null, 10, violations);
        constraints.quantity("quantity", 0, 10, violations);
        constraints.quantity("quantity", 2, 10, violations);
        constraints.birthDate("birthDate", null, LocalDate.parse("2026-01-01"), violations);
        constraints.birthDate("birthDate", LocalDate.parse("2027-01-01"), LocalDate.parse("2026-01-01"), violations);
        constraints.birthDate("birthDate", LocalDate.parse("2020-01-01"), LocalDate.parse("2026-01-01"), violations);
        constraints.futureInstant("startAt", null, Instant.EPOCH, violations);
        constraints.futureInstant("startAt", Instant.EPOCH, Instant.EPOCH.plusSeconds(5), violations);
        constraints.futureInstant("startAt", Instant.EPOCH.plusSeconds(5), Instant.EPOCH, violations);
        constraints.timezone("timezone", "Mars/Base", violations);
        constraints.timezone("timezone", "Europe/Lisbon", violations);
        constraints.latitude("latitude", new BigDecimal("100"), violations);
        constraints.latitude("latitude", new BigDecimal("38.72230"), violations);
        constraints.longitude("longitude", null, violations);
        constraints.longitude("longitude", new BigDecimal("-9.13930"), violations);
        assertTrue(violations.stream().anyMatch(violation -> violation.code() == ErrorCode.INVALID_EMAIL));
        assertThrows(ApiException.class, () -> constraints.finish(violations));
        constraints.finish(List.of());
        assertEquals(80, constraints.input().nameMaxLength());
    }

    @Test
    void acceptsValidConfigurationAndRejectsAShortSecret() {
        guard.validate(properties);
        guard.run(null);
        AppProperties broken = new AppProperties(
                new AppProperties.Jwt("short", properties.jwt().issuer(), properties.jwt().rolesClaim(), 30, 7, 32, 0),
                properties.security(),
                properties.pagination(),
                properties.storage(),
                properties.billing(),
                properties.appointments(),
                properties.weather(),
                properties.breeds(),
                properties.animals(),
                properties.reports(),
                properties.input(),
                properties.cors(),
                properties.bootstrap(),
                properties.http(),
                properties.errors(),
                properties.sorting()
        );
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> guard.validate(broken));
        assertEquals(ErrorCode.CONFIG_INVALID.code(), error.getMessage());
    }

    @Test
    void rejectsAnInvalidConfiguredPattern() {
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> InputConstraints.compile("["));
        assertEquals(ErrorCode.PATTERN_INVALID.code(), error.getMessage());
        AppProperties.Input input = properties.input();
        AppProperties broken = new AppProperties(
                properties.jwt(),
                properties.security(),
                properties.pagination(),
                properties.storage(),
                properties.billing(),
                properties.appointments(),
                properties.weather(),
                properties.breeds(),
                properties.animals(),
                properties.reports(),
                new AppProperties.Input(
                        input.passwordMinLength(),
                        input.passwordMaxLength(),
                        input.passwordRequireUpper(),
                        input.passwordRequireLower(),
                        input.passwordRequireDigit(),
                        "[",
                        input.emailMaxLength(),
                        input.nameMaxLength(),
                        input.phonePattern(),
                        input.phoneMaxLength(),
                        input.codePattern(),
                        input.codeMaxLength(),
                        input.textMaxLength(),
                        input.microchipMaxLength(),
                        input.breedMaxLength(),
                        input.speciesMaxLength(),
                        input.cityMaxLength(),
                        input.clinicNameMaxLength(),
                        input.timezoneMaxLength(),
                        input.licenseMaxLength(),
                        input.specializationMaxLength()
                ),
                properties.cors(),
                properties.bootstrap(),
                properties.http(),
                properties.errors(),
                properties.sorting()
        );
        assertThrows(IllegalStateException.class, () -> InputConstraints.from(broken, policy));
    }
}
