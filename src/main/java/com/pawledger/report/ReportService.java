package com.pawledger.report;

import com.pawledger.animal.AnimalRepository;
import com.pawledger.appointment.AppointmentRepository;
import com.pawledger.billing.InvoiceRepository;
import com.pawledger.common.time.InstantRange;
import com.pawledger.config.AppProperties;
import com.pawledger.report.ReportModels.AnimalCensusRow;
import com.pawledger.report.ReportModels.RevenueRow;
import com.pawledger.report.ReportModels.VeterinarianLoadRow;
import com.pawledger.user.AccessRules;
import com.pawledger.user.UserService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Administrative aggregates.
 */
@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final InvoiceRepository invoiceRepository;
    private final AppointmentRepository appointmentRepository;
    private final AnimalRepository animalRepository;
    private final UserService userService;
    private final AccessRules accessRules;
    private final InstantRange instantRange;
    private final AppProperties properties;

    /**
     * Creates the service.
     *
     * @param invoiceRepository invoice repository
     * @param appointmentRepository appointment repository
     * @param animalRepository animal repository
     * @param userService user service
     * @param accessRules role checks
     * @param instantRange range checker
     * @param properties application properties
     */
    public ReportService(
            InvoiceRepository invoiceRepository,
            AppointmentRepository appointmentRepository,
            AnimalRepository animalRepository,
            UserService userService,
            AccessRules accessRules,
            InstantRange instantRange,
            AppProperties properties
    ) {
        this.invoiceRepository = invoiceRepository;
        this.appointmentRepository = appointmentRepository;
        this.animalRepository = animalRepository;
        this.userService = userService;
        this.accessRules = accessRules;
        this.instantRange = instantRange;
        this.properties = properties;
    }

    /**
     * Sums invoice totals by status.
     *
     * @param actorId caller id
     * @param from range start
     * @param to range end
     * @return rows
     */
    @Transactional(readOnly = true)
    public List<RevenueRow> revenue(long actorId, Instant from, Instant to) {
        requireAdmin(actorId);
        instantRange.require(from, to, properties.reports().maxRangeDays());
        List<RevenueRow> rows = new ArrayList<>();
        for (InvoiceRepository.RevenueView view : invoiceRepository.summarizeRevenue(from, to)) {
            rows.add(new RevenueRow(view.getStatus().name(), view.getTotalAmount(), view.getInvoiceCount()));
        }
        log.info("event=report_revenue rowCount={}", rows.size());
        return rows;
    }

    /**
     * Counts appointments per veterinarian.
     *
     * @param actorId caller id
     * @param from range start
     * @param to range end
     * @return rows
     */
    @Transactional(readOnly = true)
    public List<VeterinarianLoadRow> veterinarianLoad(long actorId, Instant from, Instant to) {
        requireAdmin(actorId);
        instantRange.require(from, to, properties.reports().maxRangeDays());
        List<VeterinarianLoadRow> rows = new ArrayList<>();
        for (AppointmentRepository.VeterinarianLoadView view : appointmentRepository.countByVeterinarian(from, to)) {
            rows.add(new VeterinarianLoadRow(view.getVeterinarianId(), view.getAppointmentCount()));
        }
        log.info("event=report_vet_load rowCount={}", rows.size());
        return rows;
    }

    /**
     * Counts animals by joined-inheritance type.
     *
     * @param actorId caller id
     * @return rows
     */
    @Transactional(readOnly = true)
    public List<AnimalCensusRow> animalCensus(long actorId) {
        requireAdmin(actorId);
        List<AnimalCensusRow> rows = new ArrayList<>();
        for (AnimalRepository.AnimalCensusView view : animalRepository.countByType()) {
            rows.add(new AnimalCensusRow(view.getAnimalType(), view.getAnimalCount()));
        }
        log.info("event=report_animal_census rowCount={}", rows.size());
        return rows;
    }

    private void requireAdmin(long actorId) {
        accessRules.requireAdmin(userService.requireUser(actorId));
    }
}
