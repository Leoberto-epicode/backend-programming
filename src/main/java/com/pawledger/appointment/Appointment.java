package com.pawledger.appointment;

import com.pawledger.animal.Animal;
import com.pawledger.clinic.Clinic;
import com.pawledger.config.ColumnLimits;
import com.pawledger.integration.weather.WeatherRisk;
import com.pawledger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Scheduled visit for one animal.
 */
@Entity
@Table(name = "appointments")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id", nullable = false)
    private Animal animal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "veterinarian_id", nullable = false)
    private User veterinarian;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinic_id", nullable = false)
    private Clinic clinic;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AppointmentStatus status;

    @Column(name = "reason_code", nullable = false, length = ColumnLimits.CODE)
    private String reasonCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "weather_risk", nullable = false, length = 32)
    private WeatherRisk weatherRisk;

    @Column(name = "temperature_celsius", precision = 5, scale = 2)
    private BigDecimal temperatureCelsius;

    @Column(name = "precipitation_probability", precision = 5, scale = 2)
    private BigDecimal precipitationProbability;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /**
     * Creates an empty appointment for JPA.
     */
    protected Appointment() {
    }

    /**
     * Creates a requested appointment.
     *
     * @param animal animal
     * @param veterinarian veterinarian
     * @param clinic clinic
     * @param startAt start
     * @param endAt end
     * @param reasonCode reason code
     * @param weatherRisk weather risk
     * @param temperatureCelsius temperature, or null
     * @param precipitationProbability precipitation, or null
     * @param createdAt creation instant
     */
    public Appointment(
            Animal animal,
            User veterinarian,
            Clinic clinic,
            Instant startAt,
            Instant endAt,
            String reasonCode,
            WeatherRisk weatherRisk,
            BigDecimal temperatureCelsius,
            BigDecimal precipitationProbability,
            Instant createdAt
    ) {
        this.animal = animal;
        this.veterinarian = veterinarian;
        this.clinic = clinic;
        this.startAt = startAt;
        this.endAt = endAt;
        this.status = AppointmentStatus.REQUESTED;
        this.reasonCode = reasonCode;
        this.weatherRisk = weatherRisk;
        this.temperatureCelsius = temperatureCelsius;
        this.precipitationProbability = precipitationProbability;
        this.createdAt = createdAt;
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
     * Returns the animal.
     *
     * @return animal
     */
    public Animal getAnimal() {
        return animal;
    }

    /**
     * Returns the veterinarian.
     *
     * @return veterinarian
     */
    public User getVeterinarian() {
        return veterinarian;
    }

    /**
     * Returns the clinic.
     *
     * @return clinic
     */
    public Clinic getClinic() {
        return clinic;
    }

    /**
     * Returns the start.
     *
     * @return start
     */
    public Instant getStartAt() {
        return startAt;
    }

    /**
     * Returns the end.
     *
     * @return end
     */
    public Instant getEndAt() {
        return endAt;
    }

    /**
     * Returns the status.
     *
     * @return status
     */
    public AppointmentStatus getStatus() {
        return status;
    }

    /**
     * Returns the reason code.
     *
     * @return reason code
     */
    public String getReasonCode() {
        return reasonCode;
    }

    /**
     * Returns the weather risk.
     *
     * @return weather risk
     */
    public WeatherRisk getWeatherRisk() {
        return weatherRisk;
    }

    /**
     * Returns the temperature.
     *
     * @return temperature, or null
     */
    public BigDecimal getTemperatureCelsius() {
        return temperatureCelsius;
    }

    /**
     * Returns the precipitation probability.
     *
     * @return probability, or null
     */
    public BigDecimal getPrecipitationProbability() {
        return precipitationProbability;
    }

    /**
     * Returns the creation instant.
     *
     * @return creation instant
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Moves the appointment to a new status.
     *
     * @param status new status
     */
    public void changeStatus(AppointmentStatus status) {
        this.status = status;
    }
}
