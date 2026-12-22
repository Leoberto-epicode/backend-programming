package com.pawledger.clinic;

import com.pawledger.config.ColumnLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Clinic location used for appointments and weather lookups.
 */
@Entity
@Table(name = "clinics")
public class Clinic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = ColumnLimits.CLINIC_NAME)
    private String name;

    @Column(nullable = false, length = ColumnLimits.CITY)
    private String city;

    @Column(nullable = false, precision = 8, scale = 5)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 8, scale = 5)
    private BigDecimal longitude;

    @Column(nullable = false, length = ColumnLimits.TIMEZONE)
    private String timezone;

    /**
     * Creates an empty clinic for JPA.
     */
    protected Clinic() {
    }

    /**
     * Creates a clinic.
     *
     * @param name name
     * @param city city
     * @param latitude latitude
     * @param longitude longitude
     * @param timezone timezone id
     */
    public Clinic(String name, String city, BigDecimal latitude, BigDecimal longitude, String timezone) {
        this.name = name;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezone = timezone;
    }

    /**
     * Returns the identifier.
     *
     * @return identifier, or null when transient
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the name.
     *
     * @return name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the city.
     *
     * @return city
     */
    public String getCity() {
        return city;
    }

    /**
     * Returns the latitude.
     *
     * @return latitude
     */
    public BigDecimal getLatitude() {
        return latitude;
    }

    /**
     * Returns the longitude.
     *
     * @return longitude
     */
    public BigDecimal getLongitude() {
        return longitude;
    }

    /**
     * Returns the timezone.
     *
     * @return timezone id
     */
    public String getTimezone() {
        return timezone;
    }
}
