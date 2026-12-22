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
 * Cat, with a breed taken from the external catalog.
 */
@Entity
@Table(name = "cats")
@DiscriminatorValue("CAT")
@PrimaryKeyJoinColumn(name = "id")
public class Cat extends Animal {

    @Column(nullable = false, length = ColumnLimits.BREED)
    private String breed;

    @Column(name = "indoor_only", nullable = false)
    private boolean indoorOnly;

    /**
     * Creates an empty cat for JPA.
     */
    protected Cat() {
    }

    /**
     * Creates a cat.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip, or null
     * @param owner owner
     * @param createdAt creation instant
     * @param breed canonical breed
     * @param indoorOnly whether the cat lives indoors
     */
    public Cat(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            User owner,
            Instant createdAt,
            String breed,
            boolean indoorOnly
    ) {
        super(name, birthDate, sex, weightKg, microchip, owner, createdAt);
        this.breed = breed;
        this.indoorOnly = indoorOnly;
    }

    /**
     * Returns the breed.
     *
     * @return canonical breed
     */
    public String getBreed() {
        return breed;
    }

    /**
     * Returns whether the cat lives indoors.
     *
     * @return true when the cat is indoor only
     */
    public boolean isIndoorOnly() {
        return indoorOnly;
    }

    /**
     * Replaces the breed.
     *
     * @param breed canonical breed
     */
    public void changeBreed(String breed) {
        this.breed = breed;
    }

    /**
     * Replaces the indoor flag.
     *
     * @param indoorOnly whether the cat lives indoors
     */
    public void changeIndoorOnly(boolean indoorOnly) {
        this.indoorOnly = indoorOnly;
    }
}
