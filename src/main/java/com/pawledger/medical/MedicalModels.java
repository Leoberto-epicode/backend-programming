package com.pawledger.medical;

import java.time.Instant;

/**
 * Medical record payloads.
 */
public final class MedicalModels {

    private MedicalModels() {
    }

    /**
     * Record creation.
     *
     * @param appointmentId appointment id
     * @param diagnosisCode diagnosis code
     * @param summary clinical summary
     * @param followUpRequired whether follow-up is required
     */
    public record CreateMedicalRecordRequest(
            Long appointmentId,
            String diagnosisCode,
            String summary,
            Boolean followUpRequired
    ) {
    }

    /**
     * Record view.
     *
     * @param id identifier
     * @param appointmentId appointment id
     * @param authorId author id
     * @param diagnosisCode diagnosis code
     * @param summary clinical summary
     * @param followUpRequired whether follow-up is required
     * @param createdAt creation instant
     */
    public record MedicalRecordResponse(
            Long id,
            Long appointmentId,
            Long authorId,
            String diagnosisCode,
            String summary,
            boolean followUpRequired,
            Instant createdAt
    ) {
    }
}
