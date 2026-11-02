package com.privasearch.preprocessing;

import java.text.Normalizer.Form;
import java.util.Locale;

/**
 * Handles text normalization: lowercasing, diacritics/accents removal,
 * and standardizing whitespace.
 */
public class Normalizer {

    /**
     * Normalizes a string:
     * 1. Converts to lower case (Locale.ROOT for consistency across platforms).
     * 2. Decomposes accented characters into base characters and strips diacritics.
     * 3. Trims surrounding whitespace.
     */
    public String normalize(String text) {
        if (text == null) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        // Decompose unicode (e.g., 'é' -> 'e' + combining accent)
        String decomposed = java.text.Normalizer.normalize(lower, Form.NFD);
        // Remove combining diacritical marks
        String clean = decomposed.replaceAll("\\p{M}", "");
        return clean.trim();
    }

    /**
     * Normalizes an individual term token. Strips leading and trailing non-alphanumerics.
     */
    public String normalizeTerm(String term) {
        if (term == null) {
            return "";
        }
        String normalized = normalize(term);
        // Strip leading/trailing non-alphanumeric characters
        return normalized.replaceAll("^[^a-z0-9]+|[^a-z0-9]+$", "");
    }
}
