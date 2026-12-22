package com.pawledger.appointment;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Appointment persistence.
 */
public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    /**
     * Returns whether an animal has an appointment.
     *
     * @param animalId animal id
     * @return true when an appointment exists
     */
    boolean existsByAnimal_Id(Long animalId);

    /**
     * Counts appointments that overlap a veterinarian's interval, ignoring cancelled visits.
     *
     * @param veterinarianId veterinarian id
     * @param startAt interval start
     * @param endAt interval end
     * @param cancelled status that does not block the slot
     * @return overlap count
     */
    @Query("""
            select count(a) from Appointment a
            where a.veterinarian.id = :veterinarianId
              and a.status <> :cancelled
              and a.startAt < :endAt
              and a.endAt > :startAt
            """)
    long countOverlapping(
            @Param("veterinarianId") Long veterinarianId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt,
            @Param("cancelled") AppointmentStatus cancelled
    );

    /**
     * Returns a clinic schedule for the configured statuses.
     *
     * @param clinicId clinic id
     * @param from range start
     * @param to range end
     * @param statuses included statuses
     * @return rows ordered by start time
     */
    @Query("""
            select new com.pawledger.appointment.ClinicScheduleRow(
                a.id, a.startAt, a.endAt, a.status, an.id, an.name, v.id, c.id
            )
            from Appointment a
            join a.animal an
            join a.veterinarian v
            join a.clinic c
            where c.id = :clinicId
              and a.startAt >= :from
              and a.startAt < :to
              and a.status in :statuses
            order by a.startAt asc
            """)
    List<ClinicScheduleRow> findSchedule(
            @Param("clinicId") Long clinicId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("statuses") Collection<AppointmentStatus> statuses
    );

    /**
     * Counts appointments per veterinarian.
     *
     * @param from range start
     * @param to range end
     * @return aggregates
     */
    @Query("""
            select a.veterinarian.id as veterinarianId, count(a) as appointmentCount
            from Appointment a
            where a.startAt >= :from and a.startAt < :to
            group by a.veterinarian.id
            order by count(a) desc
            """)
    List<VeterinarianLoadView> countByVeterinarian(@Param("from") Instant from, @Param("to") Instant to);

    /**
     * Veterinarian load row.
     */
    interface VeterinarianLoadView {

        /**
         * Returns the veterinarian id.
         *
         * @return veterinarian id
         */
        Long getVeterinarianId();

        /**
         * Returns the appointment count.
         *
         * @return count
         */
        long getAppointmentCount();
    }
}
