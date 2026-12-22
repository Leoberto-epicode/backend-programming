package com.pawledger.config;

/**
 * HTTP paths that form the public API contract.
 *
 * <p>Annotations and security matchers both use these constants so the contract lives in one place.
 */
public final class ApiPaths {

    /** API prefix. */
    public static final String BASE = "/api/v1";

    /** Authentication collection. */
    public static final String AUTH = BASE + "/auth";

    /** Owner self-registration. */
    public static final String REGISTER = AUTH + "/register";

    /** Login. */
    public static final String LOGIN = AUTH + "/login";

    /** Refresh rotation. */
    public static final String REFRESH = AUTH + "/refresh";

    /** Refresh token revocation. */
    public static final String LOGOUT = AUTH + "/logout";

    /** User collection. */
    public static final String USERS = BASE + "/users";

    /** Current user. */
    public static final String ME = USERS + "/me";

    /** Current user password. */
    public static final String ME_PASSWORD = ME + "/password";

    /** Current user profile image. */
    public static final String ME_PROFILE_IMAGE = ME + "/profile-image";

    /** Breed catalogs. */
    public static final String BREEDS = BASE + "/breeds";

    /** Dog breeds. */
    public static final String DOG_BREEDS = BREEDS + "/dogs";

    /** Cat breeds. */
    public static final String CAT_BREEDS = BREEDS + "/cats";

    /** Animal collection. */
    public static final String ANIMALS = BASE + "/animals";

    /** Dog collection. */
    public static final String DOGS = ANIMALS + "/dogs";

    /** Cat collection. */
    public static final String CATS = ANIMALS + "/cats";

    /** Exotic collection. */
    public static final String EXOTICS = ANIMALS + "/exotics";

    /** Clinic collection. */
    public static final String CLINICS = BASE + "/clinics";

    /** Appointment collection. */
    public static final String APPOINTMENTS = BASE + "/appointments";

    /** Clinic schedule. */
    public static final String APPOINTMENT_SCHEDULE = APPOINTMENTS + "/schedule";

    /** Medical record collection. */
    public static final String MEDICAL_RECORDS = BASE + "/medical-records";

    /** Invoice collection. */
    public static final String INVOICES = BASE + "/invoices";

    /** Report collection. */
    public static final String REPORTS = BASE + "/reports";

    /** Revenue report. */
    public static final String REVENUE_REPORT = REPORTS + "/revenue";

    /** Veterinarian load report. */
    public static final String VET_LOAD_REPORT = REPORTS + "/appointments-by-veterinarian";

    /** Animal census report. */
    public static final String ANIMAL_CENSUS_REPORT = REPORTS + "/animals-by-type";

    /** Process health. */
    public static final String HEALTH = "/actuator/health";

    private ApiPaths() {
    }
}
