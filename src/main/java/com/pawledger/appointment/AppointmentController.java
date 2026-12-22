package com.pawledger.appointment;

import com.pawledger.appointment.AppointmentModels.AppointmentResponse;
import com.pawledger.appointment.AppointmentModels.CreateAppointmentRequest;
import com.pawledger.appointment.AppointmentModels.UpdateAppointmentStatusRequest;
import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.config.ApiPaths;
import com.pawledger.web.Responses;
import java.time.Instant;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Appointment endpoints.
 */
@RestController
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final CurrentUserAccessor currentUserAccessor;
    private final Responses responses;

    /**
     * Creates the controller.
     *
     * @param appointmentService appointment service
     * @param currentUserAccessor current user
     * @param responses response helper
     */
    public AppointmentController(
            AppointmentService appointmentService,
            CurrentUserAccessor currentUserAccessor,
            Responses responses
    ) {
        this.appointmentService = appointmentService;
        this.currentUserAccessor = currentUserAccessor;
        this.responses = responses;
    }

    /**
     * Books an appointment.
     *
     * @param request booking payload
     * @return created appointment
     */
    @PostMapping(ApiPaths.APPOINTMENTS)
    public ResponseEntity<AppointmentResponse> book(@RequestBody CreateAppointmentRequest request) {
        AppointmentResponse created = appointmentService.book(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.APPOINTMENTS, created.id(), created);
    }

    /**
     * Lists appointments.
     *
     * @param status optional status
     * @param veterinarianId optional veterinarian
     * @param clinicId optional clinic
     * @param animalId optional animal
     * @param ownerId optional owner
     * @param from range start
     * @param to range end
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @GetMapping(ApiPaths.APPOINTMENTS)
    public PageResponse<AppointmentResponse> list(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) Long veterinarianId,
            @RequestParam(required = false) Long clinicId,
            @RequestParam(required = false) Long animalId,
            @RequestParam(required = false) Long ownerId,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        return appointmentService.list(
                currentUserAccessor.requireUserId(),
                status,
                veterinarianId,
                clinicId,
                animalId,
                ownerId,
                from,
                to,
                page,
                size,
                sort,
                direction
        );
    }

    /**
     * Returns a clinic schedule.
     *
     * @param clinicId clinic id
     * @param from range start
     * @param to range end
     * @return rows
     */
    @GetMapping(ApiPaths.APPOINTMENT_SCHEDULE)
    public List<ClinicScheduleRow> schedule(
            @RequestParam Long clinicId,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        return appointmentService.schedule(currentUserAccessor.requireUserId(), clinicId, from, to);
    }

    /**
     * Returns one appointment.
     *
     * @param id appointment id
     * @return appointment
     */
    @GetMapping(ApiPaths.APPOINTMENTS + "/{id}")
    public AppointmentResponse get(@PathVariable long id) {
        return appointmentService.get(currentUserAccessor.requireUserId(), id);
    }

    /**
     * Changes an appointment status.
     *
     * @param id appointment id
     * @param request status payload
     * @return appointment
     */
    @PatchMapping(ApiPaths.APPOINTMENTS + "/{id}/status")
    public AppointmentResponse changeStatus(@PathVariable long id, @RequestBody UpdateAppointmentStatusRequest request) {
        return appointmentService.changeStatus(currentUserAccessor.requireUserId(), id, request.status());
    }
}
