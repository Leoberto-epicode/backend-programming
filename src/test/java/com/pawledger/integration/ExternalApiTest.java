package com.pawledger.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawledger.common.error.ApiException;
import com.pawledger.integration.breed.BreedCatalog;
import com.pawledger.integration.breed.BreedHttpClient;
import com.pawledger.integration.breed.CatBreedParser;
import com.pawledger.integration.breed.DogBreedParser;
import com.pawledger.integration.weather.OpenMeteoParser;
import com.pawledger.integration.weather.WeatherClient;
import com.pawledger.integration.weather.WeatherRisk;
import com.pawledger.integration.weather.WeatherRiskEvaluator;
import com.pawledger.integration.weather.WeatherSnapshot;
import com.pawledger.support.TestProperties;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ExternalApiTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T15:30:00Z"), ZoneOffset.UTC);

    @Test
    void parsesBreedCatalogsAndClassifiesWeather() {
        DogBreedParser dogs = new DogBreedParser(objectMapper);
        assertEquals(ListOf("hound", "afghan hound"), dogs.parse("{\"message\":{\"hound\":[\"afghan\"]},\"status\":\"success\"}"));
        assertThrows(IllegalArgumentException.class, () -> dogs.parse("{\"message\":[]}"));
        CatBreedParser cats = new CatBreedParser(objectMapper);
        assertEquals("Abyssinian", cats.parse("{\"data\":[{\"breed\":\" Abyssinian \"}],\"last_page\":1}").breeds().get(0));
        assertThrows(IllegalArgumentException.class, () -> cats.parse("{\"data\":[],\"last_page\":1}"));
        OpenMeteoParser parser = new OpenMeteoParser(objectMapper);
        WeatherSnapshot snapshot = parser.parse(
                "{\"hourly\":{\"time\":[\"2026-01-01T15:00\"],\"temperature_2m\":[31.5],\"precipitation_probability\":[80]}}",
                clock.instant(),
                ZoneOffset.UTC,
                "temperature_2m",
                "precipitation_probability"
        );
        assertEquals(new BigDecimal("31.5"), snapshot.temperatureCelsius());
        WeatherRiskEvaluator evaluator = new WeatherRiskEvaluator();
        assertEquals(WeatherRisk.HEAT, evaluator.evaluate(new BigDecimal("31"), new BigDecimal("10"), TestProperties.valid().weather()));
        assertEquals(WeatherRisk.COLD, evaluator.evaluate(new BigDecimal("4"), new BigDecimal("10"), TestProperties.valid().weather()));
        assertEquals(WeatherRisk.PRECIPITATION, evaluator.evaluate(new BigDecimal("12"), new BigDecimal("80"), TestProperties.valid().weather()));
        assertEquals(WeatherRisk.NONE, evaluator.evaluate(new BigDecimal("12"), new BigDecimal("10"), TestProperties.valid().weather()));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("{}", clock.instant(), ZoneOffset.UTC, "temperature_2m", "precipitation_probability"));
    }

    @Test
    void loadsCatalogsAndForecastsOverHttp() {
        RestClient.Builder breedBuilder = RestClient.builder().baseUrl("https://example.test");
        MockRestServiceServer breedServer = MockRestServiceServer.bindTo(breedBuilder).build();
        RestClient breedClient = breedBuilder.build();
        breedServer.expect(requestTo("https://example.test/dogs")).andRespond(withSuccess("{\"message\":{\"akita\":[]}}", MediaType.APPLICATION_JSON));
        BreedHttpClient http = new BreedHttpClient();
        assertTrue(http.get(breedClient, "/dogs", "DOG").contains("akita"));
        RestClient.Builder failingBuilder = RestClient.builder().baseUrl("https://example.test");
        MockRestServiceServer failingServer = MockRestServiceServer.bindTo(failingBuilder).build();
        failingServer.expect(requestTo("https://example.test/down")).andRespond(withServerError());
        assertThrows(ApiException.class, () -> http.get(failingBuilder.build(), "/down", "DOG"));

        RestClient.Builder dogBuilder = RestClient.builder().baseUrl("https://dogs.test");
        MockRestServiceServer dogServer = MockRestServiceServer.bindTo(dogBuilder).build();
        RestClient dogs = dogBuilder.build();
        RestClient.Builder catBuilder = RestClient.builder().baseUrl("https://cats.test");
        MockRestServiceServer catServer = MockRestServiceServer.bindTo(catBuilder).build();
        RestClient cats = catBuilder.build();
        dogServer.expect(requestTo("https://dogs.test/api/breeds/list/all"))
                .andRespond(withSuccess("{\"message\":{\"labrador\":[]}}", MediaType.APPLICATION_JSON));
        catServer.expect(requestTo("https://cats.test/breeds?limit=100&page=1"))
                .andRespond(withSuccess("{\"data\":[{\"breed\":\"Abyssinian\"}],\"last_page\":1}", MediaType.APPLICATION_JSON));
        BreedCatalog catalog = new BreedCatalog(
                dogs,
                cats,
                http,
                new DogBreedParser(objectMapper),
                new CatBreedParser(objectMapper),
                TestProperties.valid(),
                clock
        );
        assertEquals("labrador", catalog.requireDogBreed(" Labrador "));
        assertEquals("Abyssinian", catalog.requireCatBreed("abyssinian"));
        assertEquals(1, catalog.dogBreeds().size());
        assertEquals(1, catalog.catBreeds().size());
        assertEquals("labrador", catalog.normalize(" Labrador "));
        assertThrows(ApiException.class, () -> catalog.requireDogBreed("unknown"));

        RestClient.Builder weatherBuilder = RestClient.builder().baseUrl("https://weather.test");
        MockRestServiceServer weatherServer = MockRestServiceServer.bindTo(weatherBuilder).build();
        RestClient weather = weatherBuilder.build();
        weatherServer.expect(request -> assertTrue(request.getURI().getPath().contains("/v1/forecast")))
                .andRespond(withSuccess(
                        "{\"hourly\":{\"time\":[\"2026-01-01T15:00\"],\"temperature_2m\":[12.0],\"precipitation_probability\":[5]}}",
                        MediaType.APPLICATION_JSON
                ));
        WeatherClient client = new WeatherClient(weather, new OpenMeteoParser(objectMapper), TestProperties.valid());
        WeatherSnapshot snapshot = client.fetch(new BigDecimal("38.7"), new BigDecimal("-9.1"), clock.instant());
        assertEquals(new BigDecimal("12.0"), snapshot.temperatureCelsius());
        weatherServer.verify();
    }

    @Test
    void createsClients() {
        RestClient client = new RestClientFactory().create("https://example.test", 100, 100, "pawledger-test");
        assertTrue(client != null);
    }

    private java.util.List<String> ListOf(String... values) {
        return java.util.List.of(values);
    }
}
