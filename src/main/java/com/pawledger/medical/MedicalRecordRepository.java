package com.pawledger.medical;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Medical record persistence.
 */
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    /**
     * Returns whether an appointment already has a record.
     *
     * @param appointmentId appointment id
     * @return true when a record exists
     */
    boolean existsByAppointment_Id(Long appointmentId);

    /**
     * Lists records for one animal inside a time range.
     *
     * @param animalId animal id
     * @param from range start
     * @param to range end
     * @return records
     */
    @Query("""
            select m from MedicalRecord m
            where m.appointment.animal.id = :animalId
              and m.createdAt >= :from
              and m.createdAt < :to
            order by m.createdAt desc
            """)
    List<MedicalRecord> findByAnimalAndRange(
            @Param("animalId") Long animalId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
