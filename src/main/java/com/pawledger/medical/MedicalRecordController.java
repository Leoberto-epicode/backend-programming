package com.pawledger.medical;

import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.config.ApiPaths;
import com.pawledger.medical.MedicalModels.CreateMedicalRecordRequest;
import com.pawledger.medical.MedicalModels.MedicalRecordResponse;
import com.pawledger.web.Responses;
import java.time.Instant;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Medical record endpoints.
 */
@RestController
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;
    private final CurrentUserAccessor currentUserAccessor;
    private final Responses responses;

    /**
     * Creates the controller.
     *
     * @param medicalRecordService record service
     * @param currentUserAccessor current user
     * @param responses response helper
     */
    public MedicalRecordController(
            MedicalRecordService medicalRecordService,
            CurrentUserAccessor currentUserAccessor,
            Responses responses
    ) {
        this.medicalRecordService = medicalRecordService;
        this.currentUserAccessor = currentUserAccessor;
        this.responses = responses;
    }

    /**
     * Creates a medical record.
     *
     * @param request record payload
     * @return created record
     */
    @PostMapping(ApiPaths.MEDICAL_RECORDS)
    public ResponseEntity<MedicalRecordResponse> create(@RequestBody CreateMedicalRecordRequest request) {
        MedicalRecordResponse created = medicalRecordService.create(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.MEDICAL_RECORDS, created.id(), created);
    }

    /**
     * Lists records for an animal.
     *
     * @param animalId animal id
     * @param from range start
     * @param to range end
     * @return records
     */
    @GetMapping(ApiPaths.MEDICAL_RECORDS)
    public List<MedicalRecordResponse> list(
            @RequestParam Long animalId,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        return medicalRecordService.list(currentUserAccessor.requireUserId(), animalId, from, to);
    }

    /**
     * Returns one record.
     *
     * @param id record id
     * @return record
     */
    @GetMapping(ApiPaths.MEDICAL_RECORDS + "/{id}")
    public MedicalRecordResponse get(@PathVariable long id) {
        return medicalRecordService.get(currentUserAccessor.requireUserId(), id);
    }
}
