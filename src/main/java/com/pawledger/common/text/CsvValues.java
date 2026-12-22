package com.pawledger.common.text;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits comma-separated configuration values.
 */
public final class CsvValues {

    /**
     * Creates a splitter.
     */
    public CsvValues() {
    }

    /**
     * Splits a comma-separated string into trimmed items.
     *
     * @param value raw configuration value, possibly null
     * @return trimmed non-blank items
     */
    public List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        String[] parts = value.split(",");
        List<String> results = new ArrayList<>();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            results.add(part.trim());
        }
        return List.copyOf(results);
    }
}
