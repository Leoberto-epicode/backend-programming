package com.pawledger.billing;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Invoice persistence.
 */
public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {

    /**
     * Returns whether an appointment already has an invoice.
     *
     * @param appointmentId appointment id
     * @return true when an invoice exists
     */
    boolean existsByAppointment_Id(Long appointmentId);

    /**
     * Sums invoice totals by status inside a time range.
     *
     * @param from range start
     * @param to range end
     * @return aggregates
     */
    @Query("""
            select i.status as status, coalesce(sum(i.totalAmount), 0) as totalAmount, count(i) as invoiceCount
            from Invoice i
            where i.issuedAt >= :from and i.issuedAt < :to
            group by i.status
            order by i.status
            """)
    List<RevenueView> summarizeRevenue(@Param("from") Instant from, @Param("to") Instant to);

    /**
     * Revenue aggregate row.
     */
    interface RevenueView {

        /**
         * Returns the status.
         *
         * @return status
         */
        InvoiceStatus getStatus();

        /**
         * Returns the summed total.
         *
         * @return total
         */
        java.math.BigDecimal getTotalAmount();

        /**
         * Returns the invoice count.
         *
         * @return count
         */
        long getInvoiceCount();
    }
}
