package com.pawledger.billing;

/**
 * Invoice lifecycle.
 */
public enum InvoiceStatus {
    /** Issued and unpaid. */
    ISSUED,
    /** Paid. */
    PAID,
    /** Voided. */
    VOID;

    /**
     * Returns whether this status can move to the target.
     *
     * @param target requested status
     * @return true when the transition is allowed
     */
    public boolean canTransitionTo(InvoiceStatus target) {
        if (this == ISSUED && target == PAID) {
            return true;
        }
        if (this == ISSUED && target == VOID) {
            return true;
        }
        return false;
    }
}
