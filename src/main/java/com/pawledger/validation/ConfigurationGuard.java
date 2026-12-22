package com.pawledger.validation;

import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.config.AppProperties;
import com.pawledger.config.ColumnLimits;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Fails startup when configuration cannot be used safely.
 */
@Component
@Order(0)
public final class ConfigurationGuard implements ApplicationRunner {

    private final AppProperties properties;
    private final InputConstraints constraints;
    private final PasswordPolicy passwordPolicy;
    private final TextNormalizer textNormalizer;

    /**
     * Creates the guard.
     *
     * @param properties application properties
     * @param constraints request constraints
     * @param passwordPolicy password rules
     * @param textNormalizer text normalizer
     */
    public ConfigurationGuard(
            AppProperties properties,
            InputConstraints constraints,
            PasswordPolicy passwordPolicy,
            TextNormalizer textNormalizer
    ) {
        this.properties = properties;
        this.constraints = constraints;
        this.passwordPolicy = passwordPolicy;
        this.textNormalizer = textNormalizer;
    }

    /**
     * Validates configuration before the application serves traffic.
     *
     * @param args startup arguments, unused
     */
    @Override
    public void run(ApplicationArguments args) {
        validate(properties);
    }

    /**
     * Validates the supplied properties.
     *
     * @param properties properties to check
     */
    public void validate(AppProperties properties) {
        require(validJwt(properties.jwt()), ErrorCode.CONFIG_INVALID);
        require(validSecurity(properties.security()), ErrorCode.CONFIG_INVALID);
        require(validPagination(properties.pagination()), ErrorCode.CONFIG_INVALID);
        require(validStorage(properties.storage()), ErrorCode.CONFIG_INVALID);
        require(validBilling(properties.billing()), ErrorCode.CONFIG_INVALID);
        require(validAppointments(properties.appointments()), ErrorCode.CONFIG_INVALID);
        require(validWeather(properties.weather()), ErrorCode.CONFIG_INVALID);
        require(validBreeds(properties.breeds()), ErrorCode.CONFIG_INVALID);
        require(validAnimals(properties.animals()), ErrorCode.CONFIG_INVALID);
        require(properties.reports().maxRangeDays() > 0, ErrorCode.CONFIG_INVALID);
        require(validInput(properties.input()), ErrorCode.CONFIG_INVALID);
        require(validCors(properties.cors()), ErrorCode.CONFIG_INVALID);
        require(validHttp(properties.http()), ErrorCode.CONFIG_INVALID);
        require(validLocale(properties.errors().locale()), ErrorCode.CONFIG_INVALID);
        require(validSorting(properties.sorting()), ErrorCode.CONFIG_INVALID);
        requireBootstrap(properties.bootstrap(), properties.input());
    }

    private boolean validJwt(AppProperties.Jwt jwt) {
        if (jwt.secret() == null || jwt.issuer() == null || jwt.issuer().isBlank()) {
            return false;
        }
        if (jwt.rolesClaim() == null || jwt.rolesClaim().isBlank()) {
            return false;
        }
        byte[] secretBytes = jwt.secret().getBytes(StandardCharsets.UTF_8);
        if (jwt.minSecretBytes() < ColumnLimits.HMAC_SHA256_KEY || secretBytes.length < jwt.minSecretBytes()) {
            return false;
        }
        return jwt.accessTokenMinutes() > 0 && jwt.refreshTokenDays() > 0 && jwt.clockSkewSeconds() >= 0;
    }

    private boolean validSecurity(AppProperties.Security security) {
        if (security.bcryptStrength() < 4 || security.bcryptStrength() > 31) {
            return false;
        }
        if (security.authorizationHeader() == null || security.authorizationHeader().isBlank()) {
            return false;
        }
        if (security.bearerPrefix() == null || security.bearerPrefix().isBlank()) {
            return false;
        }
        if (security.tokenType() == null || security.tokenType().isBlank()) {
            return false;
        }
        if (security.refreshTokenBytes() < 16) {
            return false;
        }
        return digestAvailable(security.tokenHashAlgorithm());
    }

    private boolean validPagination(AppProperties.Pagination pagination) {
        if (pagination.defaultPage() < 0 || pagination.defaultSize() < 1 || pagination.maxSize() < 1) {
            return false;
        }
        if (pagination.defaultSize() > pagination.maxSize()) {
            return false;
        }
        String direction = pagination.defaultDirection();
        return "ASC".equals(direction) || "DESC".equals(direction);
    }

    private boolean validStorage(AppProperties.Storage storage) {
        if (storage.profileImageDir() == null || storage.profileImageDir().isBlank() || storage.maxBytes() < 1) {
            return false;
        }
        return storage.allowedContentTypes() != null && !storage.allowedContentTypes().isEmpty();
    }

    private boolean validBilling(AppProperties.Billing billing) {
        if (!isoCurrency(billing.currency())) {
            return false;
        }
        if (billing.consultationFee() == null || billing.consultationFee().compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        if (billing.consultationFee().scale() > 2 || billing.quantityMax() < 1) {
            return false;
        }
        if (billing.unitPriceMax() == null || billing.unitPriceMax().compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        List<FieldViolation> violations = new ArrayList<>();
        constraints.code("consultationServiceCode", billing.consultationServiceCode(), violations);
        return violations.isEmpty();
    }

    private boolean validAppointments(AppProperties.Appointments appointments) {
        if (appointments.slotMinutes() < 1 || appointments.minimumLeadMinutes() < 0) {
            return false;
        }
        return appointments.scheduleStatusCodes() != null && !appointments.scheduleStatusCodes().isEmpty();
    }

    private boolean validWeather(AppProperties.Weather weather) {
        if (!httpsOrigin(weather.baseUrl()) || weather.forecastPath() == null || !weather.forecastPath().startsWith("/")) {
            return false;
        }
        if (weather.connectTimeoutMs() < 1 || weather.readTimeoutMs() < 1) {
            return false;
        }
        if (weather.temperatureUnit() == null || weather.temperatureUnit().isBlank()) {
            return false;
        }
        if (weather.hourlyTemperatureField() == null || weather.hourlyTemperatureField().isBlank()) {
            return false;
        }
        if (weather.hourlyPrecipitationField() == null || weather.hourlyPrecipitationField().isBlank()) {
            return false;
        }
        if (!knownZone(weather.timezone())) {
            return false;
        }
        if (weather.heatCelsius() == null || weather.coldCelsius() == null) {
            return false;
        }
        if (weather.heatCelsius().compareTo(weather.coldCelsius()) <= 0) {
            return false;
        }
        BigDecimal threshold = weather.precipitationPercentThreshold();
        if (threshold == null) {
            return false;
        }
        return threshold.compareTo(BigDecimal.ZERO) >= 0 && threshold.compareTo(new BigDecimal("100")) <= 0;
    }

    private boolean validBreeds(AppProperties.Breeds breeds) {
        if (!httpsOrigin(breeds.dogBaseUrl()) || !httpsOrigin(breeds.catBaseUrl())) {
            return false;
        }
        if (breeds.dogListPath() == null || !breeds.dogListPath().startsWith("/")) {
            return false;
        }
        if (breeds.catListPath() == null || !breeds.catListPath().startsWith("/")) {
            return false;
        }
        if (breeds.catPageSize() < 1 || breeds.catLimitParam() == null || breeds.catLimitParam().isBlank()) {
            return false;
        }
        if (breeds.catPageParam() == null || breeds.catPageParam().isBlank()) {
            return false;
        }
        return breeds.cacheMinutes() > 0 && breeds.connectTimeoutMs() > 0 && breeds.readTimeoutMs() > 0;
    }

    private boolean validAnimals(AppProperties.Animals animals) {
        if (animals.weightMaxKg() == null || animals.weightMaxKg().compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        if (animals.dogSizeBands() == null || animals.dogSizeBands().isEmpty()) {
            return false;
        }
        Set<String> codes = new HashSet<>();
        List<AppProperties.SizeBand> ordered = new ArrayList<>(animals.dogSizeBands());
        ordered.sort(Comparator.comparing(AppProperties.SizeBand::maxKg));
        for (AppProperties.SizeBand band : ordered) {
            if (band.code() == null || band.code().isBlank() || band.code().length() > ColumnLimits.SIZE_CATEGORY) {
                return false;
            }
            if (band.maxKg() == null || band.maxKg().compareTo(BigDecimal.ZERO) <= 0) {
                return false;
            }
            if (!codes.add(band.code())) {
                return false;
            }
        }
        return ordered.get(ordered.size() - 1).maxKg().compareTo(animals.weightMaxKg()) == 0;
    }

    private boolean validInput(AppProperties.Input input) {
        if (input.passwordMinLength() < 1 || input.passwordMaxLength() > ColumnLimits.BCRYPT_PASSWORD) {
            return false;
        }
        if (input.passwordMinLength() > input.passwordMaxLength()) {
            return false;
        }
        if (input.emailMaxLength() < 3 || input.emailMaxLength() > ColumnLimits.EMAIL) {
            return false;
        }
        if (input.nameMaxLength() < 1 || input.nameMaxLength() > ColumnLimits.NAME) {
            return false;
        }
        if (input.phoneMaxLength() < 1 || input.phoneMaxLength() > ColumnLimits.PHONE) {
            return false;
        }
        if (input.codeMaxLength() < 1 || input.codeMaxLength() > ColumnLimits.CODE) {
            return false;
        }
        if (input.textMaxLength() < 1 || input.textMaxLength() > ColumnLimits.SUMMARY) {
            return false;
        }
        if (input.microchipMaxLength() < 1 || input.microchipMaxLength() > ColumnLimits.MICROCHIP) {
            return false;
        }
        if (input.breedMaxLength() < 1 || input.breedMaxLength() > ColumnLimits.BREED) {
            return false;
        }
        if (input.speciesMaxLength() < 1 || input.speciesMaxLength() > ColumnLimits.SPECIES) {
            return false;
        }
        if (input.cityMaxLength() < 1 || input.cityMaxLength() > ColumnLimits.CITY) {
            return false;
        }
        if (input.clinicNameMaxLength() < 1 || input.clinicNameMaxLength() > ColumnLimits.CLINIC_NAME) {
            return false;
        }
        if (input.timezoneMaxLength() < 1 || input.timezoneMaxLength() > ColumnLimits.TIMEZONE) {
            return false;
        }
        if (input.licenseMaxLength() < 1 || input.licenseMaxLength() > ColumnLimits.LICENSE) {
            return false;
        }
        return input.specializationMaxLength() >= 1 && input.specializationMaxLength() <= ColumnLimits.SPECIALIZATION;
    }

    private boolean validCors(AppProperties.Cors cors) {
        if (cors.allowedOrigins() == null || cors.allowedOrigins().isBlank()) {
            return false;
        }
        if (cors.allowedMethods() == null || cors.allowedMethods().isBlank()) {
            return false;
        }
        if (cors.allowedHeaders() == null || cors.allowedHeaders().isBlank()) {
            return false;
        }
        return cors.maxAgeSeconds() >= 0;
    }

    private boolean validHttp(AppProperties.Http http) {
        if (http.userAgent() == null || http.userAgent().isBlank()) {
            return false;
        }
        return http.requestIdHeader() != null && !http.requestIdHeader().isBlank();
    }

    private boolean validSorting(AppProperties.Sorting sorting) {
        if (!validSort(sorting.users()) || !validSort(sorting.animals()) || !validSort(sorting.dogs())) {
            return false;
        }
        if (!validSort(sorting.cats()) || !validSort(sorting.exotics()) || !validSort(sorting.clinics())) {
            return false;
        }
        return validSort(sorting.appointments()) && validSort(sorting.invoices());
    }

    private boolean validSort(AppProperties.ResourceSort sort) {
        if (sort == null || sort.allowed() == null || sort.allowed().isEmpty() || sort.defaultField() == null) {
            return false;
        }
        return sort.allowed().contains(sort.defaultField());
    }

    private void requireBootstrap(AppProperties.Bootstrap bootstrap, AppProperties.Input input) {
        if (!bootstrap.enabled()) {
            return;
        }
        List<FieldViolation> violations = new ArrayList<>();
        constraints.email("email", textNormalizer.email(bootstrap.email()), violations);
        passwordPolicy.check("password", bootstrap.password(), input, violations);
        constraints.personName("firstName", textNormalizer.collapse(bootstrap.firstName()), violations);
        constraints.personName("lastName", textNormalizer.collapse(bootstrap.lastName()), violations);
        constraints.phone("phone", textNormalizer.blankToNull(bootstrap.phone()), violations);
        require(violations.isEmpty(), ErrorCode.BOOTSTRAP_INVALID);
    }

    private boolean digestAvailable(String algorithm) {
        if (algorithm == null || algorithm.isBlank()) {
            return false;
        }
        try {
            MessageDigest.getInstance(algorithm);
            return true;
        } catch (NoSuchAlgorithmException ex) {
            return false;
        }
    }

    private boolean isoCurrency(String value) {
        if (value == null || value.length() != ColumnLimits.CURRENCY) {
            return false;
        }
        for (int index = 0; index < value.length(); index++) {
            if (!Character.isUpperCase(value.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    private boolean httpsOrigin(String value) {
        if (value == null || !value.startsWith("https://") || value.endsWith("/")) {
            return false;
        }
        return value.length() > "https://".length();
    }

    private boolean knownZone(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            ZoneId.of(value);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private boolean validLocale(String tag) {
        if (tag == null || tag.isBlank()) {
            return false;
        }
        return Locale.forLanguageTag(tag).getLanguage().equals(tag);
    }

    private void require(boolean condition, ErrorCode code) {
        if (condition) {
            return;
        }
        throw new IllegalStateException(code.code());
    }
}
