package com.pawledger.billing;

import com.pawledger.config.ColumnLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * One priced service on an invoice.
 */
@Entity
@Table(name = "invoice_lines")
public class InvoiceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(name = "service_code", nullable = false, length = ColumnLimits.CODE)
    private String serviceCode;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    /**
     * Creates an empty line for JPA.
     */
    protected InvoiceLine() {
    }

    /**
     * Creates a line.
     *
     * @param serviceCode service code
     * @param quantity quantity
     * @param unitPrice unit price
     * @param lineTotal line total
     */
    public InvoiceLine(String serviceCode, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        this.serviceCode = serviceCode;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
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
     * Returns the invoice.
     *
     * @return invoice
     */
    public Invoice getInvoice() {
        return invoice;
    }

    /**
     * Returns the service code.
     *
     * @return service code
     */
    public String getServiceCode() {
        return serviceCode;
    }

    /**
     * Returns the quantity.
     *
     * @return quantity
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Returns the unit price.
     *
     * @return unit price
     */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * Returns the line total.
     *
     * @return line total
     */
    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    /**
     * Attaches the line to an invoice.
     *
     * @param invoice invoice
     */
    public void assignInvoice(Invoice invoice) {
        this.invoice = invoice;
    }
}
