package com.pawledger.billing;

import com.pawledger.appointment.Appointment;
import com.pawledger.appointment.AppointmentService;
import com.pawledger.appointment.AppointmentStatus;
import com.pawledger.billing.InvoiceModels.CreateInvoiceRequest;
import com.pawledger.billing.InvoiceModels.InvoiceLineRequest;
import com.pawledger.billing.InvoiceModels.InvoiceLineResponse;
import com.pawledger.billing.InvoiceModels.InvoiceResponse;
import com.pawledger.billing.InvoiceModels.UpdateInvoiceStatusRequest;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.money.MoneyCalculator;
import com.pawledger.common.paging.PageRequestFactory;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.common.time.InstantRange;
import com.pawledger.config.AppProperties;
import com.pawledger.user.AccessRules;
import com.pawledger.user.RoleName;
import com.pawledger.user.User;
import com.pawledger.user.UserService;
import com.pawledger.validation.InputConstraints;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Invoices for completed appointments.
 */
@Service
public class InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceService.class);

    private final InvoiceRepository invoiceRepository;
    private final AppointmentService appointmentService;
    private final UserService userService;
    private final AccessRules accessRules;
    private final InputConstraints constraints;
    private final TextNormalizer textNormalizer;
    private final MoneyCalculator moneyCalculator;
    private final InstantRange instantRange;
    private final PageRequestFactory pageRequestFactory;
    private final AppProperties properties;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param invoiceRepository invoice repository
     * @param appointmentService appointment service
     * @param userService user service
     * @param accessRules role checks
     * @param constraints input constraints
     * @param textNormalizer text normalizer
     * @param moneyCalculator money calculator
     * @param instantRange range checker
     * @param pageRequestFactory page factory
     * @param properties application properties
     * @param clock clock
     */
    public InvoiceService(
            InvoiceRepository invoiceRepository,
            AppointmentService appointmentService,
            UserService userService,
            AccessRules accessRules,
            InputConstraints constraints,
            TextNormalizer textNormalizer,
            MoneyCalculator moneyCalculator,
            InstantRange instantRange,
            PageRequestFactory pageRequestFactory,
            AppProperties properties,
            Clock clock
    ) {
        this.invoiceRepository = invoiceRepository;
        this.appointmentService = appointmentService;
        this.userService = userService;
        this.accessRules = accessRules;
        this.constraints = constraints;
        this.textNormalizer = textNormalizer;
        this.moneyCalculator = moneyCalculator;
        this.instantRange = instantRange;
        this.pageRequestFactory = pageRequestFactory;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Issues an invoice for a completed appointment.
     *
     * @param actorId caller id
     * @param request invoice payload
     * @return created invoice
     */
    @Transactional
    public InvoiceResponse create(long actorId, CreateInvoiceRequest request) {
        accessRules.requireAdmin(userService.requireUser(actorId));
        if (request.appointmentId() == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("appointmentId", ErrorCode.REQUIRED)));
        }
        Appointment appointment = appointmentService.requireAppointment(request.appointmentId());
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw ApiException.conflict(ErrorCode.INVOICE_NOT_ALLOWED);
        }
        if (invoiceRepository.existsByAppointment_Id(appointment.getId())) {
            throw ApiException.conflict(ErrorCode.INVOICE_EXISTS);
        }
        List<BigDecimal> totals = new ArrayList<>();
        Invoice invoice = new Invoice(
                appointment,
                appointment.getAnimal().getOwner(),
                properties.billing().currency(),
                BigDecimal.ZERO,
                clock.instant()
        );
        addConfiguredConsultation(invoice, totals);
        addRequestedLines(request.lines(), invoice, totals);
        invoice.changeTotal(moneyCalculator.sum(totals));
        invoiceRepository.save(invoice);
        log.info("event=invoice_created invoiceId={} appointmentId={} lineCount={}", invoice.getId(), appointment.getId(), invoice.getLines().size());
        return toResponse(invoice);
    }

    /**
     * Returns an invoice visible to the caller.
     *
     * @param actorId caller id
     * @param invoiceId invoice id
     * @return invoice
     */
    @Transactional(readOnly = true)
    public InvoiceResponse get(long actorId, long invoiceId) {
        User actor = userService.requireUser(actorId);
        Invoice invoice = requireInvoice(invoiceId);
        assertCanView(actor, invoice);
        return toResponse(invoice);
    }

    /**
     * Lists invoices inside a date range.
     *
     * @param actorId caller id
     * @param status optional status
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
    public PageResponse<InvoiceResponse> list(
            long actorId,
            InvoiceStatus status,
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
        Long scopedOwner = scopedOwner(actor, ownerId);
        Page<Invoice> result = invoiceRepository.findAll(
                InvoiceSpecifications.matching(status, scopedOwner, from, to),
                pageRequestFactory.create(
                        page,
                        size,
                        properties.pagination().defaultPage(),
                        properties.pagination().defaultSize(),
                        properties.pagination().maxSize(),
                        sort,
                        direction,
                        Set.copyOf(properties.sorting().invoices().allowed()),
                        properties.sorting().invoices().defaultField(),
                        properties.pagination().defaultDirection()
                )
        );
        List<InvoiceResponse> items = new ArrayList<>();
        for (Invoice invoice : result.getContent()) {
            items.add(toResponse(invoice));
        }
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    /**
     * Changes an invoice status.
     *
     * @param actorId caller id
     * @param invoiceId invoice id
     * @param request status payload
     * @return updated invoice
     */
    @Transactional
    public InvoiceResponse changeStatus(long actorId, long invoiceId, UpdateInvoiceStatusRequest request) {
        accessRules.requireAdmin(userService.requireUser(actorId));
        if (request.status() == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("status", ErrorCode.REQUIRED)));
        }
        Invoice invoice = requireInvoice(invoiceId);
        if (!invoice.getStatus().canTransitionTo(request.status())) {
            throw ApiException.conflict(ErrorCode.INVALID_STATUS_TRANSITION);
        }
        invoice.changeStatus(request.status());
        log.info("event=invoice_status invoiceId={} status={}", invoice.getId(), request.status().name());
        return toResponse(invoice);
    }

    private void addConfiguredConsultation(Invoice invoice, List<BigDecimal> totals) {
        BigDecimal fee = properties.billing().consultationFee();
        BigDecimal lineTotal = moneyCalculator.lineTotal(1, fee);
        invoice.addLine(new InvoiceLine(properties.billing().consultationServiceCode(), 1, fee, lineTotal));
        totals.add(lineTotal);
    }

    private void addRequestedLines(List<InvoiceLineRequest> lines, Invoice invoice, List<BigDecimal> totals) {
        if (lines == null) {
            return;
        }
        for (InvoiceLineRequest line : lines) {
            String code = textNormalizer.code(line.serviceCode());
            List<FieldViolation> violations = new ArrayList<>();
            constraints.code("serviceCode", code, violations);
            constraints.quantity("quantity", line.quantity(), properties.billing().quantityMax(), violations);
            constraints.unitPrice("unitPrice", line.unitPrice(), properties.billing().unitPriceMax(), violations);
            constraints.finish(violations);
            BigDecimal lineTotal = moneyCalculator.lineTotal(line.quantity(), line.unitPrice());
            invoice.addLine(new InvoiceLine(code, line.quantity(), line.unitPrice(), lineTotal));
            totals.add(lineTotal);
        }
    }

    private Long scopedOwner(User actor, Long ownerId) {
        if (accessRules.isAdmin(actor)) {
            return ownerId;
        }
        if (!accessRules.hasRole(actor, RoleName.PET_OWNER)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        if (ownerId != null && !ownerId.equals(actor.getId())) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        return actor.getId();
    }

    private void assertCanView(User actor, Invoice invoice) {
        if (accessRules.isAdmin(actor)) {
            return;
        }
        if (accessRules.hasRole(actor, RoleName.PET_OWNER) && invoice.getOwner().getId().equals(actor.getId())) {
            return;
        }
        throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
    }

    private Invoice requireInvoice(long invoiceId) {
        return invoiceRepository.findById(invoiceId).orElseThrow(() -> ApiException.notFound(ErrorCode.INVOICE_NOT_FOUND));
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        List<InvoiceLineResponse> lines = new ArrayList<>();
        for (InvoiceLine line : invoice.getLines()) {
            lines.add(new InvoiceLineResponse(line.getServiceCode(), line.getQuantity(), line.getUnitPrice(), line.getLineTotal()));
        }
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getAppointment().getId(),
                invoice.getOwner().getId(),
                invoice.getCurrency(),
                invoice.getStatus(),
                invoice.getTotalAmount(),
                invoice.getIssuedAt(),
                List.copyOf(lines)
        );
    }
}
