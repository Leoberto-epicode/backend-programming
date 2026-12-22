package com.pawledger.billing;

import com.pawledger.billing.InvoiceModels.CreateInvoiceRequest;
import com.pawledger.billing.InvoiceModels.InvoiceResponse;
import com.pawledger.billing.InvoiceModels.UpdateInvoiceStatusRequest;
import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.config.ApiPaths;
import com.pawledger.web.Responses;
import java.time.Instant;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Invoice endpoints.
 */
@RestController
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final CurrentUserAccessor currentUserAccessor;
    private final Responses responses;

    /**
     * Creates the controller.
     *
     * @param invoiceService invoice service
     * @param currentUserAccessor current user
     * @param responses response helper
     */
    public InvoiceController(InvoiceService invoiceService, CurrentUserAccessor currentUserAccessor, Responses responses) {
        this.invoiceService = invoiceService;
        this.currentUserAccessor = currentUserAccessor;
        this.responses = responses;
    }

    /**
     * Issues an invoice.
     *
     * @param request invoice payload
     * @return created invoice
     */
    @PostMapping(ApiPaths.INVOICES)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<InvoiceResponse> create(@RequestBody CreateInvoiceRequest request) {
        InvoiceResponse created = invoiceService.create(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.INVOICES, created.id(), created);
    }

    /**
     * Lists invoices.
     *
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
    @GetMapping(ApiPaths.INVOICES)
    public PageResponse<InvoiceResponse> list(
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) Long ownerId,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        return invoiceService.list(currentUserAccessor.requireUserId(), status, ownerId, from, to, page, size, sort, direction);
    }

    /**
     * Returns one invoice.
     *
     * @param id invoice id
     * @return invoice
     */
    @GetMapping(ApiPaths.INVOICES + "/{id}")
    public InvoiceResponse get(@PathVariable long id) {
        return invoiceService.get(currentUserAccessor.requireUserId(), id);
    }

    /**
     * Changes an invoice status.
     *
     * @param id invoice id
     * @param request status payload
     * @return invoice
     */
    @PatchMapping(ApiPaths.INVOICES + "/{id}/status")
    @PreAuthorize("hasAuthority('ADMIN')")
    public InvoiceResponse changeStatus(@PathVariable long id, @RequestBody UpdateInvoiceStatusRequest request) {
        return invoiceService.changeStatus(currentUserAccessor.requireUserId(), id, request);
    }
}
