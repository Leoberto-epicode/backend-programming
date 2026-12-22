package com.pawledger.appointment;

import com.pawledger.animal.AnimalAppointmentLookup;
import org.springframework.stereotype.Component;

/**
 * Appointment-backed answer to whether an animal can be deleted.
 */
@Component
public final class AppointmentAnimalLookup implements AnimalAppointmentLookup {

    private final AppointmentRepository appointmentRepository;

    /**
     * Creates the lookup.
     *
     * @param appointmentRepository appointment repository
     */
    public AppointmentAnimalLookup(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    /**
     * Returns whether the animal has an appointment.
     *
     * @param animalId animal id
     * @return true when an appointment exists
     */
    @Override
    public boolean existsForAnimal(long animalId) {
        return appointmentRepository.existsByAnimal_Id(animalId);
    }
}
