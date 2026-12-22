package com.pawledger.billing;

import com.pawledger.appointment.Appointment;
import com.pawledger.config.ColumnLimits;
import com.pawledger.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Invoice issued for one completed appointment.
 */
@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = ColumnLimits.CURRENCY)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private InvoiceStatus status;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceLine> lines = new ArrayList<>();

    /**
     * Creates an empty invoice for JPA.
     */
    protected Invoice() {
    }

    /**
     * Creates an issued invoice.
     *
     * @param appointment appointment
     * @param owner owner
     * @param currency currency code
     * @param totalAmount total
     * @param issuedAt issue instant
     */
    public Invoice(Appointment appointment, User owner, String currency, BigDecimal totalAmount, Instant issuedAt) {
        this.appointment = appointment;
        this.owner = owner;
        this.currency = currency;
        this.status = InvoiceStatus.ISSUED;
        this.totalAmount = totalAmount;
        this.issuedAt = issuedAt;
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
     * Returns the owner.
     *
     * @return owner
     */
    public User getOwner() {
        return owner;
    }

    /**
     * Returns the currency.
     *
     * @return currency code
     */
    public String getCurrency() {
        return currency;
    }

    /**
     * Returns the status.
     *
     * @return status
     */
    public InvoiceStatus getStatus() {
        return status;
    }

    /**
     * Returns the total.
     *
     * @return total
     */
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    /**
     * Returns the issue instant.
     *
     * @return issue instant
     */
    public Instant getIssuedAt() {
        return issuedAt;
    }

    /**
     * Returns the lines.
     *
     * @return lines
     */
    public List<InvoiceLine> getLines() {
        return lines;
    }

    /**
     * Adds a line and keeps both sides of the association.
     *
     * @param line line
     */
    public void addLine(InvoiceLine line) {
        lines.add(line);
        line.assignInvoice(this);
    }

    /**
     * Replaces the total after lines are calculated.
     *
     * @param totalAmount total
     */
    public void changeTotal(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    /**
     * Moves the invoice to a new status.
     *
     * @param status new status
     */
    public void changeStatus(InvoiceStatus status) {
        this.status = status;
    }
}
