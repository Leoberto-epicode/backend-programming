package com.pawledger.clinic;

import com.pawledger.clinic.ClinicModels.ClinicResponse;
import com.pawledger.clinic.ClinicModels.CreateClinicRequest;
import com.pawledger.clinic.ClinicModels.WeatherResponse;
import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.config.ApiPaths;
import com.pawledger.web.Responses;
import java.time.Instant;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Clinic endpoints.
 */
@RestController
public class ClinicController {

    private final ClinicService clinicService;
    private final CurrentUserAccessor currentUserAccessor;
    private final Responses responses;

    /**
     * Creates the controller.
     *
     * @param clinicService clinic service
     * @param currentUserAccessor current user
     * @param responses response helper
     */
    public ClinicController(ClinicService clinicService, CurrentUserAccessor currentUserAccessor, Responses responses) {
        this.clinicService = clinicService;
        this.currentUserAccessor = currentUserAccessor;
        this.responses = responses;
    }

    /**
     * Creates a clinic.
     *
     * @param request clinic payload
     * @return created clinic
     */
    @PostMapping(ApiPaths.CLINICS)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ClinicResponse> create(@RequestBody CreateClinicRequest request) {
        ClinicResponse created = clinicService.create(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.CLINICS, created.id(), created);
    }

    /**
     * Lists clinics.
     *
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @GetMapping(ApiPaths.CLINICS)
    public PageResponse<ClinicResponse> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        clinicService.requireActor(currentUserAccessor.requireUserId());
        return clinicService.list(page, size, sort, direction);
    }

    /**
     * Returns one clinic.
     *
     * @param id clinic id
     * @return clinic
     */
    @GetMapping(ApiPaths.CLINICS + "/{id}")
    public ClinicResponse get(@PathVariable long id) {
        clinicService.requireActor(currentUserAccessor.requireUserId());
        return clinicService.get(id);
    }

    /**
     * Previews the forecast for a clinic.
     *
     * @param id clinic id
     * @param at instant
     * @return forecast
     */
    @GetMapping(ApiPaths.CLINICS + "/{id}/weather")
    public WeatherResponse weather(@PathVariable long id, @RequestParam Instant at) {
        clinicService.requireActor(currentUserAccessor.requireUserId());
        return clinicService.previewWeather(id, at);
    }
}
