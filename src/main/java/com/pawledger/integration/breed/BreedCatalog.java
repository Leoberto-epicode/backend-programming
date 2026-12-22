package com.pawledger.integration.breed;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.config.AppProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Caches external dog and cat breed catalogs and resolves a canonical name.
 */
@Component
public class BreedCatalog {

    private static final Logger log = LoggerFactory.getLogger(BreedCatalog.class);

    private final RestClient dogClient;
    private final RestClient catClient;
    private final BreedHttpClient breedHttpClient;
    private final DogBreedParser dogBreedParser;
    private final CatBreedParser catBreedParser;
    private final AppProperties properties;
    private final Clock clock;
    private Map<String, String> dogs = Map.of();
    private Instant dogsExpire = Instant.EPOCH;
    private Map<String, String> cats = Map.of();
    private Instant catsExpire = Instant.EPOCH;

    /**
     * Creates the catalog.
     *
     * @param dogClient dog API client
     * @param catClient cat API client
     * @param breedHttpClient HTTP helper
     * @param dogBreedParser dog parser
     * @param catBreedParser cat parser
     * @param properties application properties
     * @param clock clock
     */
    public BreedCatalog(
            @Qualifier("dogBreedClient") RestClient dogClient,
            @Qualifier("catBreedClient") RestClient catClient,
            BreedHttpClient breedHttpClient,
            DogBreedParser dogBreedParser,
            CatBreedParser catBreedParser,
            AppProperties properties,
            Clock clock
    ) {
        this.dogClient = dogClient;
        this.catClient = catClient;
        this.breedHttpClient = breedHttpClient;
        this.dogBreedParser = dogBreedParser;
        this.catBreedParser = catBreedParser;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Returns cached dog breeds.
     *
     * @return canonical names
     */
    public synchronized List<String> dogBreeds() {
        refreshDogs();
        return sorted(dogs);
    }

    /**
     * Returns cached cat breeds.
     *
     * @return canonical names
     */
    public synchronized List<String> catBreeds() {
        refreshCats();
        return sorted(cats);
    }

    /**
     * Resolves a dog breed against the catalog.
     *
     * @param requested breed typed by the client
     * @return canonical breed
     */
    public synchronized String requireDogBreed(String requested) {
        refreshDogs();
        return require(dogs, requested);
    }

    /**
     * Resolves a cat breed against the catalog.
     *
     * @param requested breed typed by the client
     * @return canonical breed
     */
    public synchronized String requireCatBreed(String requested) {
        refreshCats();
        return require(cats, requested);
    }

    /**
     * Normalizes a breed for comparison.
     *
     * @param value raw breed
     * @return normalized breed
     */
    public String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private void refreshDogs() {
        if (clock.instant().isBefore(dogsExpire)) {
            return;
        }
        dogs = loadDogs();
        dogsExpire = clock.instant().plus(Duration.ofMinutes(properties.breeds().cacheMinutes()));
    }

    private void refreshCats() {
        if (clock.instant().isBefore(catsExpire)) {
            return;
        }
        cats = loadCats();
        catsExpire = clock.instant().plus(Duration.ofMinutes(properties.breeds().cacheMinutes()));
    }

    private Map<String, String> loadDogs() {
        try {
            String body = breedHttpClient.get(dogClient, properties.breeds().dogListPath(), "DOG");
            return index(dogBreedParser.parse(body));
        } catch (IllegalArgumentException ex) {
            log.warn("event=breed_parse_failed provider=DOG exceptionType={}", ex.getClass().getName());
            throw ApiException.unavailable(ErrorCode.BREED_CATALOG_UNAVAILABLE);
        }
    }

    private Map<String, String> loadCats() {
        try {
            List<String> names = new ArrayList<>();
            int page = 1;
            int lastPage = 1;
            do {
                CatBreedParser.CatBreedPage parsed = catBreedParser.parse(
                        breedHttpClient.get(catClient, catPagePath(page), "CAT")
                );
                names.addAll(parsed.breeds());
                lastPage = parsed.lastPage();
                page++;
            } while (page <= lastPage);
            return index(names);
        } catch (IllegalArgumentException ex) {
            log.warn("event=breed_parse_failed provider=CAT exceptionType={}", ex.getClass().getName());
            throw ApiException.unavailable(ErrorCode.BREED_CATALOG_UNAVAILABLE);
        }
    }

    private String catPagePath(int page) {
        AppProperties.Breeds breeds = properties.breeds();
        return breeds.catListPath()
                + "?"
                + breeds.catLimitParam()
                + "="
                + breeds.catPageSize()
                + "&"
                + breeds.catPageParam()
                + "="
                + page;
    }

    private Map<String, String> index(List<String> names) {
        Map<String, String> indexed = new LinkedHashMap<>();
        for (String name : names) {
            indexed.putIfAbsent(normalize(name), name);
        }
        return Map.copyOf(indexed);
    }

    private List<String> sorted(Map<String, String> values) {
        List<String> names = new ArrayList<>(values.values());
        names.sort(String::compareToIgnoreCase);
        return List.copyOf(names);
    }

    private String require(Map<String, String> catalog, String requested) {
        String canonical = catalog.get(normalize(requested));
        if (canonical == null) {
            throw ApiException.badRequest(ErrorCode.BREED_UNKNOWN);
        }
        return canonical;
    }
}
