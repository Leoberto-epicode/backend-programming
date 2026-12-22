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
 * Dog, with a breed taken from the external catalog and a configured size band.
 */
@Entity
@Table(name = "dogs")
@DiscriminatorValue("DOG")
@PrimaryKeyJoinColumn(name = "id")
public class Dog extends Animal {

    @Column(nullable = false, length = ColumnLimits.BREED)
    private String breed;

    @Column(name = "size_category", nullable = false, length = ColumnLimits.SIZE_CATEGORY)
    private String sizeCategory;

    /**
     * Creates an empty dog for JPA.
     */
    protected Dog() {
    }

    /**
     * Creates a dog.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip, or null
     * @param owner owner
     * @param createdAt creation instant
     * @param breed canonical breed
     * @param sizeCategory size code
     */
    public Dog(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            User owner,
            Instant createdAt,
            String breed,
            String sizeCategory
    ) {
        super(name, birthDate, sex, weightKg, microchip, owner, createdAt);
        this.breed = breed;
        this.sizeCategory = sizeCategory;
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
     * Returns the size code.
     *
     * @return size code
     */
    public String getSizeCategory() {
        return sizeCategory;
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
     * Replaces the size code.
     *
     * @param sizeCategory size code
     */
    public void changeSizeCategory(String sizeCategory) {
        this.sizeCategory = sizeCategory;
    }
}
