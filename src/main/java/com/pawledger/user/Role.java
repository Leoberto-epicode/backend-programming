package com.pawledger.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

/**
 * Persistent role row seeded by the schema migration.
 */
@Entity
@Table(name = "roles")
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 32)
    private RoleName name;

    /**
     * Creates an empty role for JPA.
     */
    protected Role() {
    }

    /**
     * Creates a role.
     *
     * @param name role name
     */
    public Role(RoleName name) {
        this.name = name;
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
     * Returns the role name.
     *
     * @return role name
     */
    public RoleName getName() {
        return name;
    }

    /**
     * Compares roles by name.
     *
     * @param other compared object
     * @return true when both roles share a name
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Role role)) {
            return false;
        }
        return name != null && name == role.name;
    }

    /**
     * Returns a hash based on the role name.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }
}
