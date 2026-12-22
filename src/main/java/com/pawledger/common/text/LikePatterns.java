package com.pawledger.common.text;

/**
 * Builds safe case-insensitive LIKE patterns.
 */
public final class LikePatterns {

    /**
     * Creates a pattern helper.
     */
    public LikePatterns() {
    }

    /**
     * Escapes LIKE wildcards and wraps the value for a contains search.
     *
     * @param value raw search text, possibly null
     * @return pattern, or null when the value is blank
     */
    public String contains(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String escaped = value.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped.toLowerCase(java.util.Locale.ROOT) + "%";
    }
}
