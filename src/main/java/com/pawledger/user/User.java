package com.pawledger.user;

import com.pawledger.config.ColumnLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Account shared by pet owners, veterinarians, and administrators.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = ColumnLimits.EMAIL)
    private String email;

    @Column(name = "password_hash", nullable = false, length = ColumnLimits.PASSWORD_HASH)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = ColumnLimits.NAME)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = ColumnLimits.NAME)
    private String lastName;

    @Column(nullable = false, length = ColumnLimits.PHONE)
    private String phone;

    @Column(name = "profile_image_key", length = ColumnLimits.IMAGE_KEY)
    private String profileImageKey;

    @Column(name = "profile_image_content_type", length = ColumnLimits.CONTENT_TYPE)
    private String profileImageContentType;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

    @Column(nullable = false)
    private boolean enabled;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    /**
     * Creates an empty user for JPA.
     */
    protected User() {
    }

    /**
     * Creates an enabled user.
     *
     * @param email normalized email
     * @param passwordHash password hash
     * @param firstName given name
     * @param lastName family name
     * @param phone phone number
     * @param registeredAt registration instant
     */
    public User(
            String email,
            String passwordHash,
            String firstName,
            String lastName,
            String phone,
            Instant registeredAt
    ) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.registeredAt = registeredAt;
        this.enabled = true;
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
     * Returns the email.
     *
     * @return normalized email
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returns the password hash.
     *
     * @return password hash
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Returns the given name.
     *
     * @return given name
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Returns the family name.
     *
     * @return family name
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * Returns the phone number.
     *
     * @return phone number
     */
    public String getPhone() {
        return phone;
    }

    /**
     * Returns the profile image key.
     *
     * @return storage key, or null when no image is stored
     */
    public String getProfileImageKey() {
        return profileImageKey;
    }

    /**
     * Returns the profile image content type.
     *
     * @return content type, or null when no image is stored
     */
    public String getProfileImageContentType() {
        return profileImageContentType;
    }

    /**
     * Returns the registration instant.
     *
     * @return registration instant
     */
    public Instant getRegisteredAt() {
        return registeredAt;
    }

    /**
     * Returns whether the account can authenticate.
     *
     * @return true when the account is enabled
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Returns the assigned roles.
     *
     * @return roles
     */
    public Set<Role> getRoles() {
        return roles;
    }

    /**
     * Returns whether the user has a role.
     *
     * @param roleName role to check
     * @return true when the role is assigned
     */
    public boolean hasRole(RoleName roleName) {
        for (Role role : roles) {
            if (role.getName() == roleName) {
                return true;
            }
        }
        return false;
    }

    /**
     * Replaces the contact fields that a user may edit.
     *
     * @param email normalized email
     * @param firstName given name
     * @param lastName family name
     * @param phone phone number
     */
    public void updateProfile(String email, String firstName, String lastName, String phone) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
    }

    /**
     * Replaces the password hash.
     *
     * @param passwordHash new hash
     */
    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Enables or disables the account.
     *
     * @param enabled new state
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Replaces the profile image metadata.
     *
     * @param key storage key
     * @param contentType stored content type
     */
    public void changeProfileImage(String key, String contentType) {
        this.profileImageKey = key;
        this.profileImageContentType = contentType;
    }

    /**
     * Replaces the role set.
     *
     * @param replacements new roles
     */
    public void replaceRoles(Set<Role> replacements) {
        roles.clear();
        roles.addAll(replacements);
    }
}
