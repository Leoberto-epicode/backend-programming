package com.pawledger.animal;

import com.pawledger.config.ColumnLimits;
import com.pawledger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Animal stored with joined subclass tables.
 *
 * <p>Dogs, cats, and exotic pets share identity, ownership, and clinical measurements. The subclass
 * tables hold only the attributes that differ.
 */
@Entity
@Table(name = "animals")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "animal_type", discriminatorType = DiscriminatorType.STRING, length = 32)
public abstract class Animal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = ColumnLimits.NAME)
    private String name;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Sex sex;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(unique = true, length = ColumnLimits.MICROCHIP)
    private String microchip;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /**
     * Creates an empty animal for JPA.
     */
    protected Animal() {
    }

    /**
     * Creates an animal.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight in kilograms
     * @param microchip microchip, or null
     * @param owner owner
     * @param createdAt creation instant
     */
    protected Animal(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weightKg,
            String microchip,
            User owner,
            Instant createdAt
    ) {
        this.name = name;
        this.birthDate = birthDate;
        this.sex = sex;
        this.weightKg = weightKg;
        this.microchip = microchip;
        this.owner = owner;
        this.createdAt = createdAt;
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
     * Returns the birth date.
     *
     * @return birth date
     */
    public LocalDate getBirthDate() {
        return birthDate;
    }

    /**
     * Returns the sex.
     *
     * @return sex
     */
    public Sex getSex() {
        return sex;
    }

    /**
     * Returns the weight.
     *
     * @return weight in kilograms
     */
    public BigDecimal getWeightKg() {
        return weightKg;
    }

    /**
     * Returns the microchip.
     *
     * @return microchip, or null
     */
    public String getMicrochip() {
        return microchip;
    }

    /**
     * Returns the owner.
     *
     * @return owner
     */
    public User getOwner() {
        return owner;
    }

    /**
     * Returns the creation instant.
     *
     * @return creation instant
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Updates the shared animal attributes.
     *
     * @param name name
     * @param birthDate birth date
     * @param sex sex
     * @param weightKg weight
     * @param microchip microchip, or null
     * @param owner owner
     */
    public void update(String name, LocalDate birthDate, Sex sex, BigDecimal weightKg, String microchip, User owner) {
        this.name = name;
        this.birthDate = birthDate;
        this.sex = sex;
        this.weightKg = weightKg;
        this.microchip = microchip;
        this.owner = owner;
    }
}
