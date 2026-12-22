package com.pawledger.report;

import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.config.ApiPaths;
import com.pawledger.report.ReportModels.AnimalCensusRow;
import com.pawledger.report.ReportModels.RevenueRow;
import com.pawledger.report.ReportModels.VeterinarianLoadRow;
import java.time.Instant;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrative report endpoints.
 */
@RestController
@PreAuthorize("hasAuthority('ADMIN')")
public class ReportController {

    private final ReportService reportService;
    private final CurrentUserAccessor currentUserAccessor;

    /**
     * Creates the controller.
     *
     * @param reportService report service
     * @param currentUserAccessor current user
     */
    public ReportController(ReportService reportService, CurrentUserAccessor currentUserAccessor) {
        this.reportService = reportService;
        this.currentUserAccessor = currentUserAccessor;
    }

    /**
     * Returns revenue grouped by status.
     *
     * @param from range start
     * @param to range end
     * @return rows
     */
    @GetMapping(ApiPaths.REVENUE_REPORT)
    public List<RevenueRow> revenue(@RequestParam Instant from, @RequestParam Instant to) {
        return reportService.revenue(currentUserAccessor.requireUserId(), from, to);
    }

    /**
     * Returns appointment volume per veterinarian.
     *
     * @param from range start
     * @param to range end
     * @return rows
     */
    @GetMapping(ApiPaths.VET_LOAD_REPORT)
    public List<VeterinarianLoadRow> veterinarianLoad(@RequestParam Instant from, @RequestParam Instant to) {
        return reportService.veterinarianLoad(currentUserAccessor.requireUserId(), from, to);
    }

    /**
     * Returns the animal census.
     *
     * @return rows
     */
    @GetMapping(ApiPaths.ANIMAL_CENSUS_REPORT)
    public List<AnimalCensusRow> animalCensus() {
        return reportService.animalCensus(currentUserAccessor.requireUserId());
    }
}
