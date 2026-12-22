package com.pawledger.integration.breed;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawledger.common.error.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Reads one page of breed names from the Cat Facts catalog.
 */
@Component
public final class CatBreedParser {

    private final ObjectMapper objectMapper;

    /**
     * Creates the parser.
     *
     * @param objectMapper JSON mapper
     */
    public CatBreedParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Parses one catalog page.
     *
     * @param json response body
     * @return breeds and the last page number
     */
    public CatBreedPage parse(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode data = root.get("data");
            if (data == null || !data.isArray()) {
                throw new IllegalArgumentException(ErrorCode.BREED_CATALOG_UNAVAILABLE.code());
            }
            List<String> breeds = new ArrayList<>();
            for (JsonNode node : data) {
                JsonNode name = node.get("breed");
                if (name == null || name.asText().isBlank()) {
                    continue;
                }
                breeds.add(name.asText().trim());
            }
            int lastPage = root.path("last_page").asInt(0);
            if (breeds.isEmpty() || lastPage < 1) {
                throw new IllegalArgumentException(ErrorCode.BREED_CATALOG_UNAVAILABLE.code());
            }
            return new CatBreedPage(List.copyOf(breeds), lastPage);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException(ErrorCode.BREED_CATALOG_UNAVAILABLE.code());
        }
    }

    /**
     * One page of the cat breed catalog.
     *
     * @param breeds breed names on this page
     * @param lastPage last page number reported by the catalog
     */
    public record CatBreedPage(List<String> breeds, int lastPage) {
    }
}
