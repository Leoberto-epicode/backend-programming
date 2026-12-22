package com.pawledger.report;

import java.math.BigDecimal;

/**
 * Report payloads.
 */
public final class ReportModels {

    private ReportModels() {
    }

    /**
     * Revenue grouped by invoice status.
     *
     * @param status status name
     * @param totalAmount summed total
     * @param invoiceCount number of invoices
     */
    public record RevenueRow(String status, BigDecimal totalAmount, long invoiceCount) {
    }

    /**
     * Appointment volume for one veterinarian.
     *
     * @param veterinarianId veterinarian id
     * @param appointmentCount number of appointments
     */
    public record VeterinarianLoadRow(long veterinarianId, long appointmentCount) {
    }

    /**
     * Number of animals of one type.
     *
     * @param animalType discriminator
     * @param animalCount number of animals
     */
    public record AnimalCensusRow(String animalType, long animalCount) {
    }
}
