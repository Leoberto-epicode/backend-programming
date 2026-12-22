package com.pawledger.animal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Exotic pet persistence.
 */
public interface ExoticPetRepository extends JpaRepository<ExoticPet, Long>, JpaSpecificationExecutor<ExoticPet> {
}
