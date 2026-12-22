package com.pawledger.animal;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Animal payloads.
 */
public final class AnimalModels {

    private AnimalModels() {
    }

    /**
     * Dog registration.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip
     * @param ownerId owner, required for administrators
     * @param breed breed
     */
    public record CreateDogRequest(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            Long ownerId,
            String breed
    ) {
    }

    /**
     * Cat registration.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip
     * @param ownerId owner, required for administrators
     * @param breed breed
     * @param indoorOnly whether the cat lives indoors
     */
    public record CreateCatRequest(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            Long ownerId,
            String breed,
            Boolean indoorOnly
    ) {
    }

    /**
     * Exotic registration.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip
     * @param ownerId owner, required for administrators
     * @param species species
     * @param enclosureType enclosure type
     */
    public record CreateExoticRequest(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            Long ownerId,
            String species,
            String enclosureType
    ) {
    }

    /**
     * Partial animal update. Null fields stay unchanged.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip; blank clears it
     * @param ownerId new owner, administrators only
     * @param breed breed
     * @param indoorOnly indoor flag for cats
     * @param species species
     * @param enclosureType enclosure type
     */
    public record UpdateAnimalRequest(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            Long ownerId,
            String breed,
            Boolean indoorOnly,
            String species,
            String enclosureType
    ) {
    }

    /**
     * Animal view.
     *
     * @param id identifier
     * @param type DOG, CAT, or EXOTIC
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip
     * @param ownerId owner id
     * @param createdAt creation instant
     * @param breed breed for dogs and cats
     * @param sizeCategory dog size code
     * @param indoorOnly cat indoor flag
     * @param species exotic species
     * @param enclosureType exotic enclosure
     */
    public record AnimalResponse(
            Long id,
            String type,
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            Long ownerId,
            Instant createdAt,
            String breed,
            String sizeCategory,
            Boolean indoorOnly,
            String species,
            String enclosureType
    ) {
    }
}
