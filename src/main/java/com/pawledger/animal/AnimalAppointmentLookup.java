package com.pawledger.animal;

/**
 * Asks whether an animal already has appointments.
 *
 * <p>The implementation lives with appointments so this package does not depend on that package.
 */
public interface AnimalAppointmentLookup {

    /**
     * Returns whether the animal has any appointment.
     *
     * @param animalId animal id
     * @return true when an appointment exists
     */
    boolean existsForAnimal(long animalId);
}
