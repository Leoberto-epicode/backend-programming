package com.pawledger.clinic;

import com.pawledger.clinic.ClinicModels.ClinicResponse;
import com.pawledger.clinic.ClinicModels.CreateClinicRequest;
import com.pawledger.clinic.ClinicModels.WeatherResponse;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.paging.PageRequestFactory;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.config.AppProperties;
import com.pawledger.integration.weather.WeatherClient;
import com.pawledger.integration.weather.WeatherRiskEvaluator;
import com.pawledger.integration.weather.WeatherSnapshot;
import com.pawledger.user.AccessRules;
import com.pawledger.user.User;
import com.pawledger.user.UserService;
import com.pawledger.validation.InputConstraints;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Clinic registration and weather preview.
 */
@Service
public class ClinicService {

    private static final Logger log = LoggerFactory.getLogger(ClinicService.class);

    private final ClinicRepository clinicRepository;
    private final UserService userService;
    private final AccessRules accessRules;
    private final InputConstraints constraints;
    private final TextNormalizer textNormalizer;
    private final WeatherClient weatherClient;
    private final WeatherRiskEvaluator weatherRiskEvaluator;
    private final AppProperties properties;
    private final PageRequestFactory pageRequestFactory;

    /**
     * Creates the service.
     *
     * @param clinicRepository clinic repository
     * @param userService user service
     * @param accessRules role checks
     * @param constraints input constraints
     * @param textNormalizer text normalizer
     * @param weatherClient weather client
     * @param weatherRiskEvaluator risk evaluator
     * @param properties application properties
     * @param pageRequestFactory page factory
     */
    public ClinicService(
            ClinicRepository clinicRepository,
            UserService userService,
            AccessRules accessRules,
            InputConstraints constraints,
            TextNormalizer textNormalizer,
            WeatherClient weatherClient,
            WeatherRiskEvaluator weatherRiskEvaluator,
            AppProperties properties,
            PageRequestFactory pageRequestFactory
    ) {
        this.clinicRepository = clinicRepository;
        this.userService = userService;
        this.accessRules = accessRules;
        this.constraints = constraints;
        this.textNormalizer = textNormalizer;
        this.weatherClient = weatherClient;
        this.weatherRiskEvaluator = weatherRiskEvaluator;
        this.properties = properties;
        this.pageRequestFactory = pageRequestFactory;
    }

    /**
     * Creates a clinic.
     *
     * @param actorId caller id
     * @param request clinic payload
     * @return created clinic
     */
    @Transactional
    public ClinicResponse create(long actorId, CreateClinicRequest request) {
        accessRules.requireAdmin(userService.requireUser(actorId));
        String name = textNormalizer.collapse(request.name());
        String city = textNormalizer.collapse(request.city());
        String timezone = textNormalizer.blankToNull(request.timezone());
        List<FieldViolation> violations = new ArrayList<>();
        constraints.freeText("name", name, true, constraints.input().clinicNameMaxLength(), violations);
        constraints.freeText("city", city, true, constraints.input().cityMaxLength(), violations);
        constraints.latitude("latitude", request.latitude(), violations);
        constraints.longitude("longitude", request.longitude(), violations);
        constraints.timezone("timezone", timezone, violations);
        constraints.finish(violations);
        Clinic clinic = clinicRepository.save(new Clinic(name, city, request.latitude(), request.longitude(), timezone));
        log.info("event=clinic_created clinicId={}", clinic.getId());
        return toResponse(clinic);
    }

    /**
     * Returns one clinic.
     *
     * @param clinicId clinic id
     * @return clinic
     */
    @Transactional(readOnly = true)
    public ClinicResponse get(long clinicId) {
        return toResponse(requireClinic(clinicId));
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
    @Transactional(readOnly = true)
    public PageResponse<ClinicResponse> list(Integer page, Integer size, String sort, String direction) {
        Pageable pageable = pageRequestFactory.create(
                page,
                size,
                properties.pagination().defaultPage(),
                properties.pagination().defaultSize(),
                properties.pagination().maxSize(),
                sort,
                direction,
                Set.copyOf(properties.sorting().clinics().allowed()),
                properties.sorting().clinics().defaultField(),
                properties.pagination().defaultDirection()
        );
        Page<Clinic> result = clinicRepository.findAll(pageable);
        List<ClinicResponse> items = new ArrayList<>();
        for (Clinic clinic : result.getContent()) {
            items.add(toResponse(clinic));
        }
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    /**
     * Previews the forecast for a clinic hour.
     *
     * @param clinicId clinic id
     * @param at instant
     * @return forecast
     */
    public WeatherResponse previewWeather(long clinicId, Instant at) {
        if (at == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("at", ErrorCode.REQUIRED)));
        }
        Clinic clinic = requireClinic(clinicId);
        WeatherSnapshot snapshot = weatherClient.fetch(clinic.getLatitude(), clinic.getLongitude(), at);
        log.info("event=weather_preview clinicId={}", clinic.getId());
        return new WeatherResponse(
                weatherRiskEvaluator.evaluate(
                        snapshot.temperatureCelsius(),
                        snapshot.precipitationPercent(),
                        properties.weather()
                ),
                snapshot.temperatureCelsius(),
                snapshot.precipitationPercent()
        );
    }

    /**
     * Loads a clinic or throws not found.
     *
     * @param clinicId clinic id
     * @return clinic
     */
    public Clinic requireClinic(long clinicId) {
        return clinicRepository.findById(clinicId).orElseThrow(() -> ApiException.notFound(ErrorCode.CLINIC_NOT_FOUND));
    }

    /**
     * Maps a clinic.
     *
     * @param clinic clinic
     * @return response
     */
    public ClinicResponse toResponse(Clinic clinic) {
        return new ClinicResponse(
                clinic.getId(),
                clinic.getName(),
                clinic.getCity(),
                clinic.getLatitude(),
                clinic.getLongitude(),
                clinic.getTimezone()
        );
    }

    /**
     * Ensures the caller exists. Listing clinics requires authentication at the HTTP layer.
     *
     * @param actorId caller id
     * @return caller
     */
    public User requireActor(long actorId) {
        return userService.requireUser(actorId);
    }
}
