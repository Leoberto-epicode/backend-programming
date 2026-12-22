package com.pawledger.config;

/**
 * Column widths from the initial schema migration.
 *
 * <p>Configuration maxima must stay within these widths. The values mirror {@code V1__init.sql}.
 */
public final class ColumnLimits {

    /** Users email column. */
    public static final int EMAIL = 320;

    /** Person name columns. */
    public static final int NAME = 80;

    /** Phone column. */
    public static final int PHONE = 32;

    /** Profile image key column. */
    public static final int IMAGE_KEY = 36;

    /** Stored content type column. */
    public static final int CONTENT_TYPE = 64;

    /** Password hash column. */
    public static final int PASSWORD_HASH = 100;

    /** License column. */
    public static final int LICENSE = 64;

    /** Specialization column. */
    public static final int SPECIALIZATION = 80;

    /** Clinic name column. */
    public static final int CLINIC_NAME = 120;

    /** City column. */
    public static final int CITY = 80;

    /** Timezone column. */
    public static final int TIMEZONE = 64;

    /** Breed columns. */
    public static final int BREED = 120;

    /** Dog size column. */
    public static final int SIZE_CATEGORY = 32;

    /** Species and enclosure columns. */
    public static final int SPECIES = 80;

    /** Microchip column. */
    public static final int MICROCHIP = 32;

    /** Reason and service code columns. */
    public static final int CODE = 64;

    /** Medical summary column. */
    public static final int SUMMARY = 2000;

    /** Currency column. */
    public static final int CURRENCY = 3;

    /** Refresh token hash column. */
    public static final int TOKEN_HASH = 64;

    /** Bcrypt input limit in bytes for a single-byte password. */
    public static final int BCRYPT_PASSWORD = 72;

    /** HS256 key length required by the JWT library. */
    public static final int HMAC_SHA256_KEY = 32;

    private ColumnLimits() {
    }
}
