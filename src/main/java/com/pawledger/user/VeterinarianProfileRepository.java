package com.pawledger.user;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Veterinarian profile persistence.
 */
public interface VeterinarianProfileRepository extends JpaRepository<VeterinarianProfile, Long> {

    /**
     * Returns whether a license is already stored.
     *
     * @param licenseNumber license number
     * @return true when the license exists
     */
    boolean existsByLicenseNumber(String licenseNumber);
}
