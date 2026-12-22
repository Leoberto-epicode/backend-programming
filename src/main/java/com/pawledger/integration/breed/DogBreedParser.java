package com.pawledger.integration.breed;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawledger.common.error.ErrorCode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Flattens the Dog CEO breed payload into display names.
 */
@Component
public final class DogBreedParser {

    private final ObjectMapper objectMapper;

    /**
     * Creates the parser.
     *
     * @param objectMapper JSON mapper
     */
    public DogBreedParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Parses a Dog CEO payload.
     *
     * @param json response body
     * @return breed names
     */
    public List<String> parse(String json) {
        try {
            JsonNode message = objectMapper.readTree(json).get("message");
            if (message == null || !message.isObject()) {
                throw new IllegalArgumentException(ErrorCode.BREED_CATALOG_UNAVAILABLE.code());
            }
            List<String> breeds = new ArrayList<>();
            Iterator<Map.Entry<String, JsonNode>> fields = message.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                String parent = field.getKey().replace('-', ' ');
                breeds.add(parent);
                if (!field.getValue().isArray()) {
                    continue;
                }
                for (JsonNode child : field.getValue()) {
                    breeds.add(child.asText().replace('-', ' ') + " " + parent);
                }
            }
            if (breeds.isEmpty()) {
                throw new IllegalArgumentException(ErrorCode.BREED_CATALOG_UNAVAILABLE.code());
            }
            return List.copyOf(breeds);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException(ErrorCode.BREED_CATALOG_UNAVAILABLE.code());
        }
    }
}
