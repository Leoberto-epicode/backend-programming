package com.pawledger.user;

import com.pawledger.config.ColumnLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Professional data stored only for veterinarian accounts.
 */
@Entity
@Table(name = "veterinarian_profiles")
public class VeterinarianProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "license_number", nullable = false, unique = true, length = ColumnLimits.LICENSE)
    private String licenseNumber;

    @Column(nullable = false, length = ColumnLimits.SPECIALIZATION)
    private String specialization;

    /**
     * Creates an empty profile for JPA.
     */
    protected VeterinarianProfile() {
    }

    /**
     * Creates a profile.
     *
     * @param userId veterinarian user id
     * @param licenseNumber license number
     * @param specialization specialization
     */
    public VeterinarianProfile(Long userId, String licenseNumber, String specialization) {
        this.userId = userId;
        this.licenseNumber = licenseNumber;
        this.specialization = specialization;
    }

    /**
     * Returns the user id.
     *
     * @return user id
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * Returns the license number.
     *
     * @return license number
     */
    public String getLicenseNumber() {
        return licenseNumber;
    }

    /**
     * Returns the specialization.
     *
     * @return specialization
     */
    public String getSpecialization() {
        return specialization;
    }

    /**
     * Replaces the professional fields.
     *
     * @param licenseNumber license number
     * @param specialization specialization
     */
    public void update(String licenseNumber, String specialization) {
        this.licenseNumber = licenseNumber;
        this.specialization = specialization;
    }
}
