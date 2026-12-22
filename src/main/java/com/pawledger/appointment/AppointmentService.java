package com.pawledger.appointment;

import com.pawledger.animal.Animal;
import com.pawledger.animal.AnimalService;
import com.pawledger.appointment.AppointmentModels.AppointmentResponse;
import com.pawledger.appointment.AppointmentModels.CreateAppointmentRequest;
import com.pawledger.clinic.Clinic;
import com.pawledger.clinic.ClinicService;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.paging.PageRequestFactory;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.common.time.InstantRange;
import com.pawledger.config.AppProperties;
import com.pawledger.integration.weather.WeatherClient;
import com.pawledger.integration.weather.WeatherRisk;
import com.pawledger.integration.weather.WeatherRiskEvaluator;
import com.pawledger.integration.weather.WeatherSnapshot;
import com.pawledger.user.AccessRules;
import com.pawledger.user.RoleName;
import com.pawledger.user.User;
import com.pawledger.user.UserService;
import com.pawledger.user.VeterinarianProfileRepository;
import com.pawledger.validation.InputConstraints;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Appointment booking, search, and status changes.
 */
@Service
public class AppointmentService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);

    private final AppointmentRepository appointmentRepository;
    private final AnimalService animalService;
    private final ClinicService clinicService;
    private final UserService userService;
    private final VeterinarianProfileRepository veterinarianProfileRepository;
    private final AccessRules accessRules;
    private final InputConstraints constraints;
    private final TextNormalizer textNormalizer;
    private final InstantRange instantRange;
    private final WeatherClient weatherClient;
    private final WeatherRiskEvaluator weatherRiskEvaluator;
    private final ScheduleStatuses scheduleStatuses;
    private final PageRequestFactory pageRequestFactory;
    private final AppProperties properties;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param appointmentRepository appointment repository
     * @param animalService animal service
     * @param clinicService clinic service
     * @param userService user service
     * @param veterinarianProfileRepository veterinarian repository
     * @param accessRules role checks
     * @param constraints input constraints
     * @param textNormalizer text normalizer
     * @param instantRange range checker
     * @param weatherClient weather client
     * @param weatherRiskEvaluator risk evaluator
     * @param scheduleStatuses schedule statuses
     * @param pageRequestFactory page factory
     * @param properties application properties
     * @param clock clock
     */
    public AppointmentService(
            AppointmentRepository appointmentRepository,
            AnimalService animalService,
            ClinicService clinicService,
            UserService userService,
            VeterinarianProfileRepository veterinarianProfileRepository,
            AccessRules accessRules,
            InputConstraints constraints,
            TextNormalizer textNormalizer,
            InstantRange instantRange,
            WeatherClient weatherClient,
            WeatherRiskEvaluator weatherRiskEvaluator,
            ScheduleStatuses scheduleStatuses,
            PageRequestFactory pageRequestFactory,
            AppProperties properties,
            Clock clock
    ) {
        this.appointmentRepository = appointmentRepository;
        this.animalService = animalService;
        this.clinicService = clinicService;
        this.userService = userService;
        this.veterinarianProfileRepository = veterinarianProfileRepository;
        this.accessRules = accessRules;
        this.constraints = constraints;
        this.textNormalizer = textNormalizer;
        this.instantRange = instantRange;
        this.weatherClient = weatherClient;
        this.weatherRiskEvaluator = weatherRiskEvaluator;
        this.scheduleStatuses = scheduleStatuses;
        this.pageRequestFactory = pageRequestFactory;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Books an appointment.
     *
     * <p>A forecast failure is stored as {@link WeatherRisk#UNAVAILABLE} and does not reject the booking.
     * The transaction is serializable so two overlapping bookings cannot both succeed.
     *
     * @param actorId caller id
     * @param request booking payload
     * @return created appointment
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AppointmentResponse book(long actorId, CreateAppointmentRequest request) {
        User actor = userService.requireUser(actorId);
        if (request.animalId() == null || request.veterinarianId() == null || request.clinicId() == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("appointment", ErrorCode.REQUIRED)));
        }
        Animal animal = animalService.requireAnimal(request.animalId());
        assertCanBook(actor, animal);
        User veterinarian = requireVeterinarian(request.veterinarianId());
        Clinic clinic = clinicService.requireClinic(request.clinicId());
        String reason = textNormalizer.code(request.reasonCode());
        List<FieldViolation> violations = new ArrayList<>();
        constraints.code("reasonCode", reason, violations);
        Instant earliest = clock.instant().plus(Duration.ofMinutes(properties.appointments().minimumLeadMinutes()));
        constraints.futureInstant("startAt", request.startAt(), earliest, violations);
        constraints.finish(violations);
        Instant end = request.startAt().plus(Duration.ofMinutes(properties.appointments().slotMinutes()));
        if (appointmentRepository.countOverlapping(veterinarian.getId(), request.startAt(), end, AppointmentStatus.CANCELLED) > 0) {
            throw ApiException.conflict(ErrorCode.APPOINTMENT_OVERLAP);
        }
        Forecast forecast = forecast(clinic, request.startAt());
        Appointment appointment = appointmentRepository.save(new Appointment(
                animal,
                veterinarian,
                clinic,
                request.startAt(),
                end,
                reason,
                forecast.risk(),
                forecast.temperature(),
                forecast.precipitation(),
                clock.instant()
        ));
        log.info(
                "event=appointment_booked appointmentId={} animalId={} veterinarianId={} clinicId={} weather={}",
                appointment.getId(),
                animal.getId(),
                veterinarian.getId(),
                clinic.getId(),
                forecast.risk().name()
        );
        return toResponse(appointment);
    }

    /**
     * Returns one visible appointment.
     *
     * @param actorId caller id
     * @param appointmentId appointment id
     * @return appointment
     */
    @Transactional(readOnly = true)
    public AppointmentResponse get(long actorId, long appointmentId) {
        User actor = userService.requireUser(actorId);
        Appointment appointment = requireAppointment(appointmentId);
        assertCanView(actor, appointment);
        return toResponse(appointment);
    }

    /**
     * Lists appointments inside a date range.
     *
     * @param actorId caller id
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
    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> list(
            long actorId,
            AppointmentStatus status,
            Long veterinarianId,
            Long clinicId,
            Long animalId,
            Long ownerId,
            Instant from,
            Instant to,
            Integer page,
            Integer size,
            String sort,
            String direction
    ) {
        User actor = userService.requireUser(actorId);
        instantRange.require(from, to, properties.reports().maxRangeDays());
        Scope scope = scope(actor, veterinarianId, ownerId);
        Page<Appointment> result = appointmentRepository.findAll(
                AppointmentSpecifications.matching(status, scope.veterinarianId(), clinicId, animalId, scope.ownerId(), from, to),
                pageRequestFactory.create(
                        page,
                        size,
                        properties.pagination().defaultPage(),
                        properties.pagination().defaultSize(),
                        properties.pagination().maxSize(),
                        sort,
                        direction,
                        Set.copyOf(properties.sorting().appointments().allowed()),
                        properties.sorting().appointments().defaultField(),
                        properties.pagination().defaultDirection()
                )
        );
        List<AppointmentResponse> items = new ArrayList<>();
        for (Appointment appointment : result.getContent()) {
            items.add(toResponse(appointment));
        }
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    /**
     * Returns the clinic schedule.
     *
     * @param actorId caller id
     * @param clinicId clinic id
     * @param from range start
     * @param to range end
     * @return rows
     */
    @Transactional(readOnly = true)
    public List<ClinicScheduleRow> schedule(long actorId, Long clinicId, Instant from, Instant to) {
        User actor = userService.requireUser(actorId);
        if (!accessRules.isAdmin(actor) && !accessRules.hasRole(actor, RoleName.VETERINARIAN)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        if (clinicId == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("clinicId", ErrorCode.REQUIRED)));
        }
        instantRange.require(from, to, properties.reports().maxRangeDays());
        clinicService.requireClinic(clinicId);
        return appointmentRepository.findSchedule(clinicId, from, to, scheduleStatuses.statuses());
    }

    /**
     * Changes an appointment status.
     *
     * @param actorId caller id
     * @param appointmentId appointment id
     * @param target target status
     * @return updated appointment
     */
    @Transactional
    public AppointmentResponse changeStatus(long actorId, long appointmentId, AppointmentStatus target) {
        User actor = userService.requireUser(actorId);
        if (target == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("status", ErrorCode.REQUIRED)));
        }
        Appointment appointment = requireAppointment(appointmentId);
        if (!appointment.getStatus().canTransitionTo(target)) {
            throw ApiException.conflict(ErrorCode.INVALID_STATUS_TRANSITION);
        }
        if (target == AppointmentStatus.CANCELLED && !canCancel(actor, appointment)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        if (target != AppointmentStatus.CANCELLED && !canStaff(actor, appointment)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        appointment.changeStatus(target);
        log.info("event=appointment_status appointmentId={} status={}", appointment.getId(), target.name());
        return toResponse(appointment);
    }

    /**
     * Loads an appointment or throws not found.
     *
     * @param appointmentId appointment id
     * @return appointment
     */
    public Appointment requireAppointment(long appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> ApiException.notFound(ErrorCode.APPOINTMENT_NOT_FOUND));
    }

    /**
     * Maps an appointment.
     *
     * @param appointment appointment
     * @return response
     */
    public AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getAnimal().getId(),
                appointment.getVeterinarian().getId(),
                appointment.getClinic().getId(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus(),
                appointment.getReasonCode(),
                appointment.getWeatherRisk(),
                appointment.getTemperatureCelsius(),
                appointment.getPrecipitationProbability(),
                appointment.getCreatedAt()
        );
    }

    private Forecast forecast(Clinic clinic, Instant start) {
        try {
            WeatherSnapshot snapshot = weatherClient.fetch(clinic.getLatitude(), clinic.getLongitude(), start);
            WeatherRisk risk = weatherRiskEvaluator.evaluate(
                    snapshot.temperatureCelsius(),
                    snapshot.precipitationPercent(),
                    properties.weather()
            );
            return new Forecast(risk, snapshot.temperatureCelsius(), snapshot.precipitationPercent());
        } catch (ApiException ex) {
            log.warn("event=weather_unavailable code={} clinicId={}", ex.code().code(), clinic.getId());
            return new Forecast(WeatherRisk.UNAVAILABLE, null, null);
        }
    }

    private User requireVeterinarian(Long veterinarianId) {
        User veterinarian = userService.requireUser(veterinarianId);
        if (!veterinarian.isEnabled() || !veterinarian.hasRole(RoleName.VETERINARIAN)) {
            throw ApiException.badRequest(ErrorCode.VET_PROFILE_REQUIRED);
        }
        if (!veterinarianProfileRepository.existsById(veterinarian.getId())) {
            throw ApiException.badRequest(ErrorCode.VET_PROFILE_REQUIRED);
        }
        return veterinarian;
    }

    private void assertCanBook(User actor, Animal animal) {
        if (accessRules.isAdmin(actor)) {
            return;
        }
        if (accessRules.hasRole(actor, RoleName.PET_OWNER) && animal.getOwner().getId().equals(actor.getId())) {
            return;
        }
        throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
    }

    private void assertCanView(User actor, Appointment appointment) {
        if (accessRules.isAdmin(actor)) {
            return;
        }
        if (accessRules.hasRole(actor, RoleName.VETERINARIAN)
                && appointment.getVeterinarian().getId().equals(actor.getId())) {
            return;
        }
        if (accessRules.hasRole(actor, RoleName.PET_OWNER)
                && appointment.getAnimal().getOwner().getId().equals(actor.getId())) {
            return;
        }
        throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
    }

    private boolean canStaff(User actor, Appointment appointment) {
        if (accessRules.isAdmin(actor)) {
            return true;
        }
        return accessRules.hasRole(actor, RoleName.VETERINARIAN)
                && appointment.getVeterinarian().getId().equals(actor.getId());
    }

    private boolean canCancel(User actor, Appointment appointment) {
        if (canStaff(actor, appointment)) {
            return true;
        }
        return accessRules.hasRole(actor, RoleName.PET_OWNER)
                && appointment.getAnimal().getOwner().getId().equals(actor.getId());
    }

    private Scope scope(User actor, Long veterinarianId, Long ownerId) {
        if (accessRules.isAdmin(actor)) {
            return new Scope(veterinarianId, ownerId);
        }
        if (accessRules.hasRole(actor, RoleName.VETERINARIAN)) {
            if (veterinarianId != null && !veterinarianId.equals(actor.getId())) {
                throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
            }
            return new Scope(actor.getId(), ownerId);
        }
        if (accessRules.hasRole(actor, RoleName.PET_OWNER)) {
            if (ownerId != null && !ownerId.equals(actor.getId())) {
                throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
            }
            return new Scope(veterinarianId, actor.getId());
        }
        throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
    }

    private record Forecast(WeatherRisk risk, BigDecimal temperature, BigDecimal precipitation) {
    }

    private record Scope(Long veterinarianId, Long ownerId) {
    }
}
