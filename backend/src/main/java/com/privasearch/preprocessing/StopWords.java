package com.privasearch.preprocessing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Manages English stop words for filtering high-frequency, low-information tokens.
 * Loads from classpath resource data/stopwords-en.txt with O(1) set membership check.
 */
public class StopWords {
    private static final Logger logger = LoggerFactory.getLogger(StopWords.class);

    private final Set<String> stopWords;

    public StopWords() {
        this("/data/stopwords-en.txt");
    }

    public StopWords(String resourcePath) {
        Set<String> words = new HashSet<>();
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim().toLowerCase();
                        if (!line.isEmpty() && !line.startsWith("#")) {
                            words.add(line);
                        }
                    }
                }
            } else {
                logger.warn("Stopwords resource not found at {}, using fallback default stopwords", resourcePath);
                addFallbackWords(words);
            }
        } catch (Exception e) {
            logger.error("Failed to load stopwords from {}: {}", resourcePath, e.getMessage());
            addFallbackWords(words);
        }
        this.stopWords = Collections.unmodifiableSet(words);
        logger.info("Loaded {} stop words", this.stopWords.size());
    }

    private void addFallbackWords(Set<String> set) {
        String[] fallback = {"a", "an", "the", "and", "or", "in", "on", "at", "to", "for", "of", "with", "is", "are", "was", "were", "it", "this", "that"};
        Collections.addAll(set, fallback);
    }

    /**
     * Checks if a term is a stop word (case-insensitive).
     */
    public boolean isStopWord(String term) {
        if (term == null || term.isEmpty()) {
            return false;
        }
        return stopWords.contains(term.toLowerCase());
    }

    public int size() {
        return stopWords.size();
    }

    public Set<String> getStopWords() {
        return stopWords;
    }
}
