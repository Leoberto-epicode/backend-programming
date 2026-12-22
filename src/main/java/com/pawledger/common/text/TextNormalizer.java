package com.pawledger.common.text;

import java.util.Locale;

/**
 * Normalizes text before validation and persistence.
 */
public final class TextNormalizer {

    /**
     * Creates a normalizer.
     */
    public TextNormalizer() {
    }

    /**
     * Trims a value and converts blank input to null.
     *
     * @param value raw value, possibly null
     * @return trimmed value, or null when blank
     */
    public String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * Trims and lowercases an email.
     *
     * @param value raw email, possibly null
     * @return normalized email, or null when blank
     */
    public String email(String value) {
        String trimmed = blankToNull(value);
        if (trimmed == null) {
            return null;
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    /**
     * Trims and uppercases a domain code.
     *
     * @param value raw code, possibly null
     * @return normalized code, or null when blank
     */
    public String code(String value) {
        String trimmed = blankToNull(value);
        if (trimmed == null) {
            return null;
        }
        return trimmed.toUpperCase(Locale.ROOT);
    }

    /**
     * Trims and collapses internal whitespace.
     *
     * @param value raw text, possibly null
     * @return collapsed text, or null when blank
     */
    public String collapse(String value) {
        String trimmed = blankToNull(value);
        if (trimmed == null) {
            return null;
        }
        return trimmed.replaceAll("\\s+", " ");
    }
}
