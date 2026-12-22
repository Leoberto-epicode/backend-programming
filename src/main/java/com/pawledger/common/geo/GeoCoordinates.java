package com.pawledger.common.geo;

import java.math.BigDecimal;

/**
 * Geographic bounds used to validate clinic coordinates.
 */
public final class GeoCoordinates {

    /** Minimum WGS84 latitude. */
    public static final BigDecimal MIN_LATITUDE = new BigDecimal("-90");

    /** Maximum WGS84 latitude. */
    public static final BigDecimal MAX_LATITUDE = new BigDecimal("90");

    /** Minimum WGS84 longitude. */
    public static final BigDecimal MIN_LONGITUDE = new BigDecimal("-180");

    /** Maximum WGS84 longitude. */
    public static final BigDecimal MAX_LONGITUDE = new BigDecimal("180");

    private GeoCoordinates() {
    }

    /**
     * Checks whether a latitude is inside the WGS84 range.
     *
     * @param latitude latitude, possibly null
     * @return true when the latitude is inside the range
     */
    public static boolean validLatitude(BigDecimal latitude) {
        if (latitude == null) {
            return false;
        }
        return latitude.compareTo(MIN_LATITUDE) >= 0 && latitude.compareTo(MAX_LATITUDE) <= 0;
    }

    /**
     * Checks whether a longitude is inside the WGS84 range.
     *
     * @param longitude longitude, possibly null
     * @return true when the longitude is inside the range
     */
    public static boolean validLongitude(BigDecimal longitude) {
        if (longitude == null) {
            return false;
        }
        return longitude.compareTo(MIN_LONGITUDE) >= 0 && longitude.compareTo(MAX_LONGITUDE) <= 0;
    }
}
