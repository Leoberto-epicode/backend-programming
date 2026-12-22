package com.pawledger.medical;

import com.pawledger.appointment.Appointment;
import com.pawledger.config.ColumnLimits;
import com.pawledger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Clinical note attached to one appointment.
 *
 * <p>The summary is stored for authorized readers and is never written to logs.
 */
@Entity
@Table(name = "medical_records")
public class MedicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(name = "diagnosis_code", nullable = false, length = ColumnLimits.CODE)
    private String diagnosisCode;

    @Column(nullable = false, length = ColumnLimits.SUMMARY)
    private String summary;

    @Column(name = "follow_up_required", nullable = false)
    private boolean followUpRequired;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /**
     * Creates an empty record for JPA.
     */
    protected MedicalRecord() {
    }

    /**
     * Creates a record.
     *
     * @param appointment appointment
     * @param author author
     * @param diagnosisCode diagnosis code
     * @param summary clinical summary
     * @param followUpRequired whether follow-up is required
     * @param createdAt creation instant
     */
    public MedicalRecord(
            Appointment appointment,
            User author,
            String diagnosisCode,
            String summary,
            boolean followUpRequired,
            Instant createdAt
    ) {
        this.appointment = appointment;
        this.author = author;
        this.diagnosisCode = diagnosisCode;
        this.summary = summary;
        this.followUpRequired = followUpRequired;
        this.createdAt = createdAt;
    }

    /**
     * Returns the identifier.
     *
     * @return identifier, or null when transient
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the appointment.
     *
     * @return appointment
     */
    public Appointment getAppointment() {
        return appointment;
    }

    /**
     * Returns the author.
     *
     * @return author
     */
    public User getAuthor() {
        return author;
    }

    /**
     * Returns the diagnosis code.
     *
     * @return diagnosis code
     */
    public String getDiagnosisCode() {
        return diagnosisCode;
    }

    /**
     * Returns the summary.
     *
     * @return summary
     */
    public String getSummary() {
        return summary;
    }

    /**
     * Returns whether follow-up is required.
     *
     * @return true when follow-up is required
     */
    public boolean isFollowUpRequired() {
        return followUpRequired;
    }

    /**
     * Returns the creation instant.
     *
     * @return creation instant
     */
    public Instant getCreatedAt() {
        return createdAt;
    }
}
