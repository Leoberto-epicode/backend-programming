package com.pawledger.medical;

import com.pawledger.animal.AnimalService;
import com.pawledger.appointment.Appointment;
import com.pawledger.appointment.AppointmentService;
import com.pawledger.appointment.AppointmentStatus;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.common.time.InstantRange;
import com.pawledger.config.AppProperties;
import com.pawledger.medical.MedicalModels.CreateMedicalRecordRequest;
import com.pawledger.medical.MedicalModels.MedicalRecordResponse;
import com.pawledger.user.AccessRules;
import com.pawledger.user.RoleName;
import com.pawledger.user.User;
import com.pawledger.user.UserService;
import com.pawledger.validation.InputConstraints;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Clinical notes.
 *
 * <p>Logs identify the record and the author. They do not include the summary.
 */
@Service
public class MedicalRecordService {

    private static final Logger log = LoggerFactory.getLogger(MedicalRecordService.class);

    private final MedicalRecordRepository medicalRecordRepository;
    private final AppointmentService appointmentService;
    private final AnimalService animalService;
    private final UserService userService;
    private final AccessRules accessRules;
    private final InputConstraints constraints;
    private final TextNormalizer textNormalizer;
    private final InstantRange instantRange;
    private final AppProperties properties;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param medicalRecordRepository record repository
     * @param appointmentService appointment service
     * @param animalService animal service
     * @param userService user service
     * @param accessRules role checks
     * @param constraints input constraints
     * @param textNormalizer text normalizer
     * @param instantRange range checker
     * @param properties application properties
     * @param clock clock
     */
    public MedicalRecordService(
            MedicalRecordRepository medicalRecordRepository,
            AppointmentService appointmentService,
            AnimalService animalService,
            UserService userService,
            AccessRules accessRules,
            InputConstraints constraints,
            TextNormalizer textNormalizer,
            InstantRange instantRange,
            AppProperties properties,
            Clock clock
    ) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.appointmentService = appointmentService;
        this.animalService = animalService;
        this.userService = userService;
        this.accessRules = accessRules;
        this.constraints = constraints;
        this.textNormalizer = textNormalizer;
        this.instantRange = instantRange;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Creates a record and completes the appointment.
     *
     * @param actorId caller id
     * @param request record payload
     * @return created record
     */
    @Transactional
    public MedicalRecordResponse create(long actorId, CreateMedicalRecordRequest request) {
        User actor = userService.requireUser(actorId);
        if (request.appointmentId() == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("appointmentId", ErrorCode.REQUIRED)));
        }
        Appointment appointment = appointmentService.requireAppointment(request.appointmentId());
        if (!canWrite(actor, appointment)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw ApiException.conflict(ErrorCode.APPOINTMENT_NOT_READY);
        }
        if (medicalRecordRepository.existsByAppointment_Id(appointment.getId())) {
            throw ApiException.conflict(ErrorCode.MEDICAL_RECORD_EXISTS);
        }
        String diagnosis = textNormalizer.code(request.diagnosisCode());
        String summary = textNormalizer.collapse(request.summary());
        List<FieldViolation> violations = new ArrayList<>();
        constraints.code("diagnosisCode", diagnosis, violations);
        constraints.freeText("summary", summary, true, constraints.input().textMaxLength(), violations);
        if (request.followUpRequired() == null) {
            violations.add(new FieldViolation("followUpRequired", ErrorCode.REQUIRED));
        }
        constraints.finish(violations);
        MedicalRecord record = medicalRecordRepository.save(new MedicalRecord(
                appointment,
                actor,
                diagnosis,
                summary,
                request.followUpRequired(),
                clock.instant()
        ));
        appointment.changeStatus(AppointmentStatus.COMPLETED);
        log.info("event=medical_record_created recordId={} appointmentId={} authorId={}", record.getId(), appointment.getId(), actor.getId());
        return toResponse(record);
    }

    /**
     * Returns one record when the caller can see the appointment.
     *
     * @param actorId caller id
     * @param recordId record id
     * @return record
     */
    @Transactional(readOnly = true)
    public MedicalRecordResponse get(long actorId, long recordId) {
        MedicalRecord record = requireRecord(recordId);
        appointmentService.get(actorId, record.getAppointment().getId());
        return toResponse(record);
    }

    /**
     * Lists records for an animal the caller can see.
     *
     * @param actorId caller id
     * @param animalId animal id
     * @param from range start
     * @param to range end
     * @return records
     */
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> list(long actorId, Long animalId, Instant from, Instant to) {
        if (animalId == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("animalId", ErrorCode.REQUIRED)));
        }
        instantRange.require(from, to, properties.reports().maxRangeDays());
        animalService.get(actorId, animalId);
        List<MedicalRecordResponse> responses = new ArrayList<>();
        for (MedicalRecord record : medicalRecordRepository.findByAnimalAndRange(animalId, from, to)) {
            responses.add(toResponse(record));
        }
        log.info("event=medical_records_listed animalId={} count={} userId={}", animalId, responses.size(), actorId);
        return responses;
    }

    private boolean canWrite(User actor, Appointment appointment) {
        if (accessRules.isAdmin(actor)) {
            return true;
        }
        return accessRules.hasRole(actor, RoleName.VETERINARIAN)
                && appointment.getVeterinarian().getId().equals(actor.getId());
    }

    private MedicalRecord requireRecord(long recordId) {
        return medicalRecordRepository.findById(recordId)
                .orElseThrow(() -> ApiException.notFound(ErrorCode.MEDICAL_RECORD_NOT_FOUND));
    }

    private MedicalRecordResponse toResponse(MedicalRecord record) {
        return new MedicalRecordResponse(
                record.getId(),
                record.getAppointment().getId(),
                record.getAuthor().getId(),
                record.getDiagnosisCode(),
                record.getSummary(),
                record.isFollowUpRequired(),
                record.getCreatedAt()
        );
    }
}
