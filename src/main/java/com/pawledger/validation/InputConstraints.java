package com.pawledger.validation;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.geo.GeoCoordinates;
import com.pawledger.config.AppProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Validates request fields using limits from configuration.
 */
public final class InputConstraints {

    private final AppProperties.Input input;
    private final PasswordPolicy passwordPolicy;
    private final Pattern emailPattern;
    private final Pattern phonePattern;
    private final Pattern codePattern;

    /**
     * Creates constraints from compiled patterns.
     *
     * @param input configured limits
     * @param passwordPolicy password rules
     * @param emailPattern compiled email pattern
     * @param phonePattern compiled phone pattern
     * @param codePattern compiled code pattern
     */
    public InputConstraints(
            AppProperties.Input input,
            PasswordPolicy passwordPolicy,
            Pattern emailPattern,
            Pattern phonePattern,
            Pattern codePattern
    ) {
        this.input = input;
        this.passwordPolicy = passwordPolicy;
        this.emailPattern = emailPattern;
        this.phonePattern = phonePattern;
        this.codePattern = codePattern;
    }

    /**
     * Builds constraints from application properties.
     *
     * @param properties application properties
     * @param passwordPolicy password rules
     * @return constraints
     */
    public static InputConstraints from(AppProperties properties, PasswordPolicy passwordPolicy) {
        AppProperties.Input input = properties.input();
        return new InputConstraints(
                input,
                passwordPolicy,
                compile(input.emailPattern()),
                compile(input.phonePattern()),
                compile(input.codePattern())
        );
    }

    /**
     * Compiles a configured pattern without echoing it when it is invalid.
     *
     * @param expression regular expression
     * @return compiled pattern
     */
    public static Pattern compile(String expression) {
        try {
            return Pattern.compile(expression);
        } catch (PatternSyntaxException ex) {
            throw new IllegalStateException(ErrorCode.PATTERN_INVALID.code());
        }
    }

    /**
     * Validates an email that has already been normalized.
     *
     * @param field field name
     * @param value normalized email, possibly null
     * @param violations collector
     */
    public void email(String field, String value, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (value.length() > input.emailMaxLength() || !emailPattern.matcher(value).matches()) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_EMAIL));
        }
    }

    /**
     * Validates a password.
     *
     * @param field field name
     * @param value raw password
     * @param violations collector
     */
    public void password(String field, String value, List<FieldViolation> violations) {
        passwordPolicy.check(field, value, input, violations);
    }

    /**
     * Validates a required person name.
     *
     * @param field field name
     * @param value name, possibly null
     * @param violations collector
     */
    public void personName(String field, String value, List<FieldViolation> violations) {
        text(field, value, true, input.nameMaxLength(), ErrorCode.INVALID_NAME, violations);
    }

    /**
     * Validates a phone number.
     *
     * @param field field name
     * @param value phone, possibly null
     * @param violations collector
     */
    public void phone(String field, String value, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (value.length() > input.phoneMaxLength() || !phonePattern.matcher(value).matches()) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_PHONE));
        }
    }

    /**
     * Validates a domain code.
     *
     * @param field field name
     * @param value code, possibly null
     * @param violations collector
     */
    public void code(String field, String value, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (value.length() > input.codeMaxLength() || !codePattern.matcher(value).matches()) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_CODE));
        }
    }

    /**
     * Validates free text.
     *
     * @param field field name
     * @param value text, possibly null
     * @param required whether null is rejected
     * @param maxLength maximum length
     * @param violations collector
     */
    public void freeText(String field, String value, boolean required, int maxLength, List<FieldViolation> violations) {
        text(field, value, required, maxLength, ErrorCode.INVALID_TEXT, violations);
    }

    /**
     * Validates a positive weight inside the configured maximum.
     *
     * @param field field name
     * @param value weight, possibly null
     * @param maximum configured maximum
     * @param violations collector
     */
    public void weight(String field, BigDecimal value, BigDecimal maximum, List<FieldViolation> violations) {
        decimal(field, value, true, new BigDecimal("0.01"), maximum, 2, violations);
    }

    /**
     * Validates a unit price.
     *
     * @param field field name
     * @param value price, possibly null
     * @param maximum configured maximum
     * @param violations collector
     */
    public void unitPrice(String field, BigDecimal value, BigDecimal maximum, List<FieldViolation> violations) {
        decimal(field, value, true, BigDecimal.ZERO, maximum, 2, violations);
    }

    /**
     * Validates a quantity.
     *
     * @param field field name
     * @param value quantity, possibly null
     * @param maximum configured maximum
     * @param violations collector
     */
    public void quantity(String field, Integer value, int maximum, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (value < 1 || value > maximum) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_QUANTITY));
        }
    }

    /**
     * Validates a birth date that is not in the future.
     *
     * @param field field name
     * @param value date, possibly null
     * @param today current date in UTC
     * @param violations collector
     */
    public void birthDate(String field, LocalDate value, LocalDate today, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (value.isAfter(today)) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_DATE));
        }
    }

    /**
     * Validates an appointment start instant.
     *
     * @param field field name
     * @param value instant, possibly null
     * @param earliest earliest accepted instant
     * @param violations collector
     */
    public void futureInstant(String field, Instant value, Instant earliest, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (value.isBefore(earliest)) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_INSTANT));
        }
    }

    /**
     * Validates a timezone identifier.
     *
     * @param field field name
     * @param value timezone, possibly null
     * @param violations collector
     */
    public void timezone(String field, String value, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (value.length() > input.timezoneMaxLength() || !knownZone(value)) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_TIMEZONE));
        }
    }

    /**
     * Validates a latitude.
     *
     * @param field field name
     * @param value latitude, possibly null
     * @param violations collector
     */
    public void latitude(String field, BigDecimal value, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (!GeoCoordinates.validLatitude(value) || value.scale() > 5) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_LATITUDE));
        }
    }

    /**
     * Validates a longitude.
     *
     * @param field field name
     * @param value longitude, possibly null
     * @param violations collector
     */
    public void longitude(String field, BigDecimal value, List<FieldViolation> violations) {
        if (value == null) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (!GeoCoordinates.validLongitude(value) || value.scale() > 5) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_LONGITUDE));
        }
    }

    /**
     * Throws when any violation was collected.
     *
     * @param violations collected violations
     */
    public void finish(List<FieldViolation> violations) {
        if (violations.isEmpty()) {
            return;
        }
        throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, violations);
    }

    /**
     * Returns the configured input limits.
     *
     * @return input limits
     */
    public AppProperties.Input input() {
        return input;
    }

    private void text(
            String field,
            String value,
            boolean required,
            int maxLength,
            ErrorCode invalid,
            List<FieldViolation> violations
    ) {
        if (value == null) {
            if (required) {
                violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            }
            return;
        }
        if (value.isBlank() || value.length() > maxLength) {
            violations.add(new FieldViolation(field, invalid));
        }
    }

    private void decimal(
            String field,
            BigDecimal value,
            boolean required,
            BigDecimal minimum,
            BigDecimal maximum,
            int scale,
            List<FieldViolation> violations
    ) {
        if (value == null) {
            if (required) {
                violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            }
            return;
        }
        if (value.scale() > scale || value.compareTo(minimum) < 0 || value.compareTo(maximum) > 0) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_DECIMAL));
        }
    }

    private boolean knownZone(String value) {
        try {
            ZoneId.of(value);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
