package com.pawledger.appointment;

/**
 * Appointment lifecycle.
 */
public enum AppointmentStatus {
    /** Waiting for the clinic to confirm. */
    REQUESTED,
    /** Accepted by the assigned veterinarian. */
    CONFIRMED,
    /** Clinical work is finished. */
    COMPLETED,
    /** Cancelled before completion. */
    CANCELLED;

    /**
     * Returns whether this status can move to the target.
     *
     * @param target requested status
     * @return true when the transition is allowed
     */
    public boolean canTransitionTo(AppointmentStatus target) {
        if (this == REQUESTED && target == CONFIRMED) {
            return true;
        }
        if (this == REQUESTED && target == CANCELLED) {
            return true;
        }
        if (this == CONFIRMED && target == COMPLETED) {
            return true;
        }
        if (this == CONFIRMED && target == CANCELLED) {
            return true;
        }
        return false;
    }
}
