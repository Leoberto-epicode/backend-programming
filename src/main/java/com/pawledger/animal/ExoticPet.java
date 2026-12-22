package com.pawledger.animal;

import com.pawledger.config.ColumnLimits;
import com.pawledger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Exotic pet that is neither a dog nor a cat.
 */
@Entity
@Table(name = "exotic_pets")
@DiscriminatorValue("EXOTIC")
@PrimaryKeyJoinColumn(name = "id")
public class ExoticPet extends Animal {

    @Column(nullable = false, length = ColumnLimits.SPECIES)
    private String species;

    @Column(name = "enclosure_type", nullable = false, length = ColumnLimits.SPECIES)
    private String enclosureType;

    /**
     * Creates an empty exotic pet for JPA.
     */
    protected ExoticPet() {
    }

    /**
     * Creates an exotic pet.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip, or null
     * @param owner owner
     * @param createdAt creation instant
     * @param species species
     * @param enclosureType enclosure type
     */
    public ExoticPet(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            User owner,
            Instant createdAt,
            String species,
            String enclosureType
    ) {
        super(name, birthDate, sex, weightKg, microchip, owner, createdAt);
        this.species = species;
        this.enclosureType = enclosureType;
    }

    /**
     * Returns the species.
     *
     * @return species
     */
    public String getSpecies() {
        return species;
    }

    /**
     * Returns the enclosure type.
     *
     * @return enclosure type
     */
    public String getEnclosureType() {
        return enclosureType;
    }

    /**
     * Replaces the species.
     *
     * @param species species
     */
    public void changeSpecies(String species) {
        this.species = species;
    }

    /**
     * Replaces the enclosure type.
     *
     * @param enclosureType enclosure type
     */
    public void changeEnclosureType(String enclosureType) {
        this.enclosureType = enclosureType;
    }
}
