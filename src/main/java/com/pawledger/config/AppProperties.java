package com.pawledger.config;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

/**
 * Externalized application settings.
 *
 * @param jwt access and refresh token settings
 * @param security password hashing and bearer header settings
 * @param pagination default page bounds
 * @param storage profile image storage
 * @param billing currency and consultation price
 * @param appointments slot and schedule settings
 * @param weather external forecast settings
 * @param breeds external breed catalog settings
 * @param animals weight and dog size settings
 * @param reports reporting limits
 * @param input validation limits and patterns
 * @param cors browser origin settings
 * @param bootstrap optional first administrator
 * @param http outbound user agent and request id header
 * @param errors error message locale
 * @param sorting allow-listed sort fields
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NestedConfigurationProperty Jwt jwt,
        @NestedConfigurationProperty Security security,
        @NestedConfigurationProperty Pagination pagination,
        @NestedConfigurationProperty Storage storage,
        @NestedConfigurationProperty Billing billing,
        @NestedConfigurationProperty Appointments appointments,
        @NestedConfigurationProperty Weather weather,
        @NestedConfigurationProperty Breeds breeds,
        @NestedConfigurationProperty Animals animals,
        @NestedConfigurationProperty Reports reports,
        @NestedConfigurationProperty Input input,
        @NestedConfigurationProperty Cors cors,
        @NestedConfigurationProperty Bootstrap bootstrap,
        @NestedConfigurationProperty Http http,
        @NestedConfigurationProperty Errors errors,
        @NestedConfigurationProperty Sorting sorting
) {

    /**
     * JWT settings.
     *
     * @param secret HMAC secret
     * @param issuer expected token issuer
     * @param rolesClaim claim name that carries role names
     * @param accessTokenMinutes access token lifetime
     * @param refreshTokenDays refresh token lifetime
     * @param minSecretBytes minimum accepted secret length
     * @param clockSkewSeconds accepted clock skew
     */
    public record Jwt(
            String secret,
            String issuer,
            String rolesClaim,
            long accessTokenMinutes,
            long refreshTokenDays,
            int minSecretBytes,
            long clockSkewSeconds
    ) {
    }

    /**
     * Security settings that are not secrets stored in code.
     *
     * @param bcryptStrength bcrypt cost
     * @param authorizationHeader header that carries the access token
     * @param bearerPrefix prefix before the token
     * @param tokenType token type returned to clients
     * @param tokenHashAlgorithm digest used for refresh tokens
     * @param refreshTokenBytes number of random bytes in a refresh token
     */
    public record Security(
            int bcryptStrength,
            String authorizationHeader,
            String bearerPrefix,
            String tokenType,
            String tokenHashAlgorithm,
            int refreshTokenBytes
    ) {
    }

    /**
     * Pagination bounds.
     *
     * @param defaultPage default page index
     * @param defaultSize default page size
     * @param maxSize maximum page size
     * @param defaultDirection default sort direction name
     */
    public record Pagination(int defaultPage, int defaultSize, int maxSize, String defaultDirection) {
    }

    /**
     * Profile image storage.
     *
     * @param profileImageDir directory that receives image bytes
     * @param maxBytes maximum accepted size
     * @param allowedContentTypes allowed media types
     */
    public record Storage(String profileImageDir, long maxBytes, List<String> allowedContentTypes) {
    }

    /**
     * Invoice defaults.
     *
     * @param currency ISO currency code
     * @param consultationFee fee added to every invoice
     * @param consultationServiceCode service code of that fee
     * @param quantityMax maximum line quantity
     * @param unitPriceMax maximum unit price
     */
    public record Billing(
            String currency,
            BigDecimal consultationFee,
            String consultationServiceCode,
            int quantityMax,
            BigDecimal unitPriceMax
    ) {
    }

    /**
     * Appointment timing.
     *
     * @param slotMinutes duration of a booked slot
     * @param minimumLeadMinutes minimum time between now and the slot start
     * @param scheduleStatusCodes statuses included in the clinic schedule
     */
    public record Appointments(int slotMinutes, int minimumLeadMinutes, List<String> scheduleStatusCodes) {
    }

    /**
     * Open-Meteo client settings.
     *
     * @param baseUrl API origin
     * @param forecastPath forecast path
     * @param connectTimeoutMs connect timeout
     * @param readTimeoutMs read timeout
     * @param temperatureUnit requested temperature unit
     * @param timezone requested timezone
     * @param hourlyTemperatureField hourly temperature field name
     * @param hourlyPrecipitationField hourly precipitation field name
     * @param heatCelsius heat risk threshold
     * @param coldCelsius cold risk threshold
     * @param precipitationPercentThreshold precipitation risk threshold in percent
     */
    public record Weather(
            String baseUrl,
            String forecastPath,
            int connectTimeoutMs,
            int readTimeoutMs,
            String temperatureUnit,
            String timezone,
            String hourlyTemperatureField,
            String hourlyPrecipitationField,
            BigDecimal heatCelsius,
            BigDecimal coldCelsius,
            BigDecimal precipitationPercentThreshold
    ) {
    }

    /**
     * Breed catalog client settings.
     *
     * @param dogBaseUrl dog API origin
     * @param dogListPath dog breed list path
     * @param catBaseUrl cat API origin
     * @param catListPath cat breed list path
     * @param catPageSize cat catalog page size
     * @param catLimitParam cat catalog page-size query parameter
     * @param catPageParam cat catalog page-number query parameter
     * @param cacheMinutes catalog cache lifetime
     * @param connectTimeoutMs connect timeout
     * @param readTimeoutMs read timeout
     */
    public record Breeds(
            String dogBaseUrl,
            String dogListPath,
            String catBaseUrl,
            String catListPath,
            int catPageSize,
            String catLimitParam,
            String catPageParam,
            int cacheMinutes,
            int connectTimeoutMs,
            int readTimeoutMs
    ) {
    }

    /**
     * Animal constraints.
     *
     * @param weightMaxKg maximum accepted weight
     * @param dogSizeBands size codes and inclusive upper bounds
     */
    public record Animals(BigDecimal weightMaxKg, List<SizeBand> dogSizeBands) {
    }

    /**
     * One dog size band.
     *
     * @param code size code stored on the dog
     * @param maxKg inclusive upper weight
     */
    public record SizeBand(String code, BigDecimal maxKg) {
    }

    /**
     * Report limits.
     *
     * @param maxRangeDays maximum report window
     */
    public record Reports(int maxRangeDays) {
    }

    /**
     * Request constraints loaded from configuration.
     *
     * @param passwordMinLength minimum password length
     * @param passwordMaxLength maximum password length
     * @param passwordRequireUpper whether an uppercase letter is required
     * @param passwordRequireLower whether a lowercase letter is required
     * @param passwordRequireDigit whether a digit is required
     * @param emailPattern email regular expression
     * @param emailMaxLength maximum email length
     * @param nameMaxLength maximum person name length
     * @param phonePattern phone regular expression
     * @param phoneMaxLength maximum phone length
     * @param codePattern domain code regular expression
     * @param codeMaxLength maximum code length
     * @param textMaxLength maximum free-text length
     * @param microchipMaxLength maximum microchip length
     * @param breedMaxLength maximum breed length
     * @param speciesMaxLength maximum species length
     * @param cityMaxLength maximum city length
     * @param clinicNameMaxLength maximum clinic name length
     * @param timezoneMaxLength maximum timezone length
     * @param licenseMaxLength maximum license length
     * @param specializationMaxLength maximum specialization length
     */
    public record Input(
            int passwordMinLength,
            int passwordMaxLength,
            boolean passwordRequireUpper,
            boolean passwordRequireLower,
            boolean passwordRequireDigit,
            String emailPattern,
            int emailMaxLength,
            int nameMaxLength,
            String phonePattern,
            int phoneMaxLength,
            String codePattern,
            int codeMaxLength,
            int textMaxLength,
            int microchipMaxLength,
            int breedMaxLength,
            int speciesMaxLength,
            int cityMaxLength,
            int clinicNameMaxLength,
            int timezoneMaxLength,
            int licenseMaxLength,
            int specializationMaxLength
    ) {
    }

    /**
     * CORS settings.
     *
     * @param allowedOrigins comma-separated origins
     * @param allowedMethods comma-separated methods
     * @param allowedHeaders comma-separated headers
     * @param maxAgeSeconds preflight cache lifetime
     */
    public record Cors(String allowedOrigins, String allowedMethods, String allowedHeaders, long maxAgeSeconds) {
    }

    /**
     * Optional first administrator created at startup.
     *
     * @param enabled whether bootstrap runs
     * @param email administrator email
     * @param password administrator password
     * @param firstName given name
     * @param lastName family name
     * @param phone phone number
     */
    public record Bootstrap(
            boolean enabled,
            String email,
            String password,
            String firstName,
            String lastName,
            String phone
    ) {
    }

    /**
     * HTTP metadata.
     *
     * @param userAgent outbound user agent
     * @param requestIdHeader response header that echoes the request id
     */
    public record Http(String userAgent, String requestIdHeader) {
    }

    /**
     * Error localization.
     *
     * @param locale language tag used for API error messages
     */
    public record Errors(String locale) {
    }

    /**
     * Sort allow-lists.
     *
     * @param users user list
     * @param animals animal list
     * @param dogs dog list
     * @param cats cat list
     * @param exotics exotic list
     * @param clinics clinic list
     * @param appointments appointment list
     * @param invoices invoice list
     */
    public record Sorting(
            ResourceSort users,
            ResourceSort animals,
            ResourceSort dogs,
            ResourceSort cats,
            ResourceSort exotics,
            ResourceSort clinics,
            ResourceSort appointments,
            ResourceSort invoices
    ) {
    }

    /**
     * Sort fields for one resource.
     *
     * @param defaultField field used when the client omits sort
     * @param allowed allowed field names
     */
    public record ResourceSort(String defaultField, List<String> allowed) {
    }
}
