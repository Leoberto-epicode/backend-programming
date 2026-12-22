package com.pawledger.user;

/**
 * Application roles.
 *
 * <p>Each role has a distinct permission set enforced by the services.
 */
public enum RoleName {
    /** Manages users, clinics, invoices, and reports. */
    ADMIN,
    /** Handles assigned appointments and medical records. */
    VETERINARIAN,
    /** Manages own animals, appointments, and invoices. */
    PET_OWNER
}
