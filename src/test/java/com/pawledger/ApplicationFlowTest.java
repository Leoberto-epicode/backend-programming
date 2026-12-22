package com.pawledger;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawledger.integration.breed.BreedCatalog;
import com.pawledger.integration.weather.WeatherClient;
import com.pawledger.integration.weather.WeatherSnapshot;
import com.pawledger.user.UserService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
class ApplicationFlowTest {

    private static PostgreSQLContainer<?> postgres;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        String externalUrl = System.getenv("PAWLEDGER_TEST_JDBC_URL");
        if (externalUrl == null || externalUrl.isBlank()) {
            postgres = new PostgreSQLContainer<>("postgres:16-alpine");
            postgres.start();
            registry.add("spring.datasource.url", postgres::getJdbcUrl);
            registry.add("spring.datasource.username", postgres::getUsername);
            registry.add("spring.datasource.password", postgres::getPassword);
        } else {
            registry.add("spring.datasource.url", () -> externalUrl);
            registry.add("spring.datasource.username", () -> env("PAWLEDGER_TEST_DB_USER"));
            registry.add("spring.datasource.password", () -> env("PAWLEDGER_TEST_DB_PASSWORD"));
        }
        registry.add("JWT_SECRET", () -> "test-secret-test-secret-test-secret");
        registry.add("app.jwt.secret", () -> "test-secret-test-secret-test-secret");
        registry.add("app.security.bcrypt-strength", () -> "4");
        registry.add("app.bootstrap.enabled", () -> "false");
        registry.add("app.storage.profile-image-dir", () -> "target/test-images");
        registry.add("DB_HOST", () -> "localhost");
        registry.add("DB_PORT", () -> "5432");
        registry.add("DB_NAME", () -> "pawledger");
        registry.add("DB_USERNAME", () -> "pawledger");
        registry.add("DB_PASSWORD", () -> "pawledger");
    }

    private static String env(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value;
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    @MockitoBean
    private BreedCatalog breedCatalog;

    @MockitoBean
    private WeatherClient weatherClient;

    @BeforeEach
    void externalApis() {
        when(breedCatalog.requireDogBreed(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
        when(breedCatalog.requireCatBreed(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
        when(breedCatalog.dogBreeds()).thenReturn(List.of("labrador"));
        when(breedCatalog.catBreeds()).thenReturn(List.of("abyssinian"));
        when(weatherClient.fetch(any(), any(), any())).thenReturn(new WeatherSnapshot(new BigDecimal("22.00"), new BigDecimal("10")));
    }

    @Test
    void runsTheClinicFlow() throws Exception {
        userService.bootstrapAdmin("admin@example.com", "ValidPassword1", "Clinic", "Admin", "+351910000000");
        String adminToken = token(login("admin@example.com", "ValidPassword1"));
        JsonNode ownerSession = registerOwner();
        String ownerToken = ownerSession.get("accessToken").asText();
        String refreshToken = ownerSession.get("refreshToken").asText();
        long ownerId = ownerSession.get("userId").asLong();

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner@example.com"));
        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", bearer(ownerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+351910000099\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+351910000099"));
        mockMvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", bearer(ownerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"ValidPassword1\",\"newPassword\":\"ValidPassword2\"}"))
                .andExpect(status().isOk());
        ownerToken = token(login("owner@example.com", "ValidPassword2"));
        byte[] jpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
        MockMultipartFile file = new MockMultipartFile("file", "portrait.jpg", "image/jpeg", jpeg);
        mockMvc.perform(multipart("/api/v1/users/me/profile-image").file(file)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImagePresent").value(true));
        mockMvc.perform(get("/api/v1/users/me/profile-image").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/" + ownerId + "/profile-image").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        JsonNode refreshed = json(mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn());
        assertTrueStatus(refreshed, "TOKEN_INVALID");
        ownerToken = token(login("owner@example.com", "ValidPassword2"));
        refreshToken = login("owner@example.com", "ValidPassword2").get("refreshToken").asText();
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/breeds/dogs").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/breeds/cats").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());

        long clinicId = json(mockMvc.perform(post("/api/v1/clinics")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Central","city":"Lisbon","latitude":38.72230,"longitude":-9.13930,"timezone":"Europe/Lisbon"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()).get("id").asLong();
        mockMvc.perform(get("/api/v1/clinics").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/clinics/" + clinicId).header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/clinics/" + clinicId + "/weather")
                        .header("Authorization", bearer(ownerToken))
                        .param("at", "2026-06-01T15:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.risk").value("NONE"));

        long vetId = json(mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"vet@example.com","password":"ValidPassword1","firstName":"Vera","lastName":"Vet","phone":"+351920000000","roles":["VETERINARIAN"],"licenseNumber":"LIC-1","specialization":"Surgery"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()).get("id").asLong();
        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(adminToken)).param("role", "VETERINARIAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems", greaterThanOrEqualTo(1)));
        mockMvc.perform(get("/api/v1/users/" + vetId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licenseNumber").value("LIC-1"));
        mockMvc.perform(put("/api/v1/users/" + vetId + "/roles")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"VETERINARIAN\"],\"licenseNumber\":\"LIC-1\",\"specialization\":\"Dentistry\"}"))
                .andExpect(status().isOk());

        long dogId = createAnimal(ownerToken, "/api/v1/animals/dogs", """
                {"name":"Rex","birthDate":"2020-01-01","sex":"MALE","weightKg":12.50,"breed":"labrador"}
                """);
        long catId = createAnimal(ownerToken, "/api/v1/animals/cats", """
                {"name":"Luna","birthDate":"2021-01-01","sex":"FEMALE","weightKg":4.00,"breed":"abyssinian","indoorOnly":true}
                """);
        long exoticId = createAnimal(ownerToken, "/api/v1/animals/exotics", """
                {"name":"Iggy","birthDate":"2022-01-01","sex":"UNKNOWN","weightKg":1.00,"species":"Iguana","enclosureType":"Terrarium"}
                """);
        mockMvc.perform(get("/api/v1/animals").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/animals/dogs").header("Authorization", bearer(ownerToken)).param("minWeight", "10").param("maxWeight", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1));
        mockMvc.perform(get("/api/v1/animals/cats").header("Authorization", bearer(ownerToken)).param("indoorOnly", "true"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/animals/exotics").header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/animals/" + dogId).header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/animals/" + dogId)
                        .header("Authorization", bearer(ownerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Rexy\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rexy"));
        mockMvc.perform(delete("/api/v1/animals/" + exoticId).header("Authorization", bearer(ownerToken)))
                .andExpect(status().isNoContent());

        String start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
        long appointmentId = json(mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", bearer(ownerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"animalId\":" + dogId + ",\"veterinarianId\":" + vetId + ",\"clinicId\":" + clinicId + ",\"startAt\":\"" + start + "\",\"reasonCode\":\"CHECKUP\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.weatherRisk").value("NONE"))
                .andReturn()).get("id").asLong();
        String from = Instant.now().toString();
        String to = Instant.now().plus(10, ChronoUnit.DAYS).toString();
        mockMvc.perform(get("/api/v1/appointments")
                        .header("Authorization", bearer(ownerToken))
                        .param("from", from)
                        .param("to", to))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/appointments/" + appointmentId).header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        String vetToken = token(login("vet@example.com", "ValidPassword1"));
        mockMvc.perform(get("/api/v1/appointments/schedule")
                        .header("Authorization", bearer(vetToken))
                        .param("clinicId", Long.toString(clinicId))
                        .param("from", from)
                        .param("to", to))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/appointments/" + appointmentId + "/status")
                        .header("Authorization", bearer(vetToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk());
        long recordId = json(mockMvc.perform(post("/api/v1/medical-records")
                        .header("Authorization", bearer(vetToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appointmentId\":" + appointmentId + ",\"diagnosisCode\":\"HEALTHY\",\"summary\":\"Routine checkup\",\"followUpRequired\":false}"))
                .andExpect(status().isCreated())
                .andReturn()).get("id").asLong();
        mockMvc.perform(get("/api/v1/medical-records/" + recordId).header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/medical-records")
                        .header("Authorization", bearer(ownerToken))
                        .param("animalId", Long.toString(dogId))
                        .param("from", from)
                        .param("to", to))
                .andExpect(status().isOk());
        long invoiceId = json(mockMvc.perform(post("/api/v1/invoices")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appointmentId\":" + appointmentId + ",\"lines\":[{\"serviceCode\":\"LAB\",\"quantity\":1,\"unitPrice\":15.00}]}"))
                .andExpect(status().isCreated())
                .andReturn()).get("id").asLong();
        mockMvc.perform(get("/api/v1/invoices/" + invoiceId).header("Authorization", bearer(ownerToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/invoices")
                        .header("Authorization", bearer(ownerToken))
                        .param("from", from)
                        .param("to", to))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/invoices/" + invoiceId + "/status")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAID\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/revenue").header("Authorization", bearer(adminToken)).param("from", from).param("to", to))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/appointments-by-veterinarian").header("Authorization", bearer(adminToken)).param("from", from).param("to", to))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/animals-by-type").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/users/" + vetId + "/enabled")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/animals/" + catId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
    }

    private JsonNode registerOwner() throws Exception {
        return json(mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"owner@example.com","password":"ValidPassword1","firstName":"Olivia","lastName":"Owner","phone":"+351910000001"}
                                """))
                .andExpect(status().isCreated())
                .andReturn());
    }

    private JsonNode login(String email, String password) throws Exception {
        return json(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn());
    }

    private long createAnimal(String token, String path, String body) throws Exception {
        return json(mockMvc.perform(post(path)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()).get("id").asLong();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String token(JsonNode session) {
        return session.get("accessToken").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private void assertTrueStatus(JsonNode body, String code) {
        org.junit.jupiter.api.Assertions.assertEquals(code, body.get("code").asText());
    }
}
