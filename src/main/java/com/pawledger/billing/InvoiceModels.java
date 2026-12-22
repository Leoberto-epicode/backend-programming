package com.pawledger.billing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Invoice payloads.
 */
public final class InvoiceModels {

    private InvoiceModels() {
    }

    /**
     * Extra invoice line.
     *
     * @param serviceCode service code
     * @param quantity quantity
     * @param unitPrice unit price
     */
    public record InvoiceLineRequest(String serviceCode, Integer quantity, BigDecimal unitPrice) {
    }

    /**
     * Invoice creation. The consultation fee is added by the service.
     *
     * @param appointmentId appointment id
     * @param lines optional extra lines
     */
    public record CreateInvoiceRequest(Long appointmentId, List<InvoiceLineRequest> lines) {
    }

    /**
     * Status change.
     *
     * @param status target status
     */
    public record UpdateInvoiceStatusRequest(InvoiceStatus status) {
    }

    /**
     * Line view.
     *
     * @param serviceCode service code
     * @param quantity quantity
     * @param unitPrice unit price
     * @param lineTotal line total
     */
    public record InvoiceLineResponse(String serviceCode, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }

    /**
     * Invoice view.
     *
     * @param id identifier
     * @param appointmentId appointment id
     * @param ownerId owner id
     * @param currency currency
     * @param status status
     * @param totalAmount total
     * @param issuedAt issue instant
     * @param lines lines
     */
    public record InvoiceResponse(
            Long id,
            Long appointmentId,
            Long ownerId,
            String currency,
            InvoiceStatus status,
            BigDecimal totalAmount,
            Instant issuedAt,
            List<InvoiceLineResponse> lines
    ) {
    }
}
