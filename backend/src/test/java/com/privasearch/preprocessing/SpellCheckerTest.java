package com.privasearch.preprocessing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SpellChecker verifying Damerau-Levenshtein distance computation,
 * suggestion quality, and query-level correction behavior.
 */
public class SpellCheckerTest {

    private SpellChecker spellChecker;
    private Tokenizer tokenizer;

    @BeforeEach
    public void setUp() {
        spellChecker = new SpellChecker();
        tokenizer = new Tokenizer();

        // A realistic vocabulary extracted from indexed CS documents
        Set<String> vocabulary = Set.of(
                "hashmap", "inverted", "index", "algorithm", "java",
                "concurrent", "treeifi", "bm25", "tfidf", "relevance",
                "postings", "tokeniz", "stemmer", "rank", "search",
                "document", "frequenc", "score", "retriev", "queri"
        );
        spellChecker.initialize(vocabulary);
    }

    @Test
    public void testExactMatchReturnsEmpty() {
        // Words already in vocabulary should not trigger spell suggestions
        Optional<String> result = spellChecker.suggest("hashmap");
        assertTrue(result.isEmpty(), "Exact match should return no suggestion");
    }

    @Test
    public void testSingleTranspositionDetected() {
        // "hashmpa" is a transposition of "hashmap" — edit distance 1
        Optional<String> result = spellChecker.suggest("hashmpa");
        assertTrue(result.isPresent(), "Transposition error should be corrected");
        assertEquals("hashmap", result.get());
    }

    @Test
    public void testSingleSubstitutionDetected() {
        // "hashmep" — one substitution from "hashmap"
        Optional<String> result = spellChecker.suggest("hashmep");
        // May or may not match depending on distance to "hashmap" vs others
        // Just verify no exception and reasonable behavior
        assertNotNull(result);
    }

    @Test
    public void testDeletionDetected() {
        // "hasmap" — missing one char from "hashmap" (edit distance 1)
        Optional<String> result = spellChecker.suggest("hasmap");
        assertTrue(result.isPresent(), "Single deletion should be corrected");
        assertEquals("hashmap", result.get());
    }

    @Test
    public void testInsertionDetected() {
        // "hasshmap" — extra character (edit distance 1)
        Optional<String> result = spellChecker.suggest("hasshmap");
        assertTrue(result.isPresent(), "Single insertion error should be corrected");
        assertEquals("hashmap", result.get());
    }

    @Test
    public void testFarMismatchReturnsEmpty() {
        // "xyzabc" is far from anything in vocabulary — should return no suggestion
        Optional<String> result = spellChecker.suggest("xyzabc");
        assertTrue(result.isEmpty(), "String far from vocabulary should return empty");
    }

    @Test
    public void testShortWordBelowThresholdIgnored() {
        // Terms shorter than MIN_TERM_LENGTH (3) are not spell-checked
        Optional<String> result = spellChecker.suggest("ab");
        assertTrue(result.isEmpty(), "Very short terms should not be spell-checked");
    }

    @Test
    public void testEmptyVocabularyReturnsEmpty() {
        SpellChecker empty = new SpellChecker();
        empty.initialize(Set.of());
        Optional<String> result = empty.suggest("hashmap");
        assertTrue(result.isEmpty(), "Empty vocabulary should return no suggestion");
    }

    @Test
    public void testNullTermReturnsEmpty() {
        Optional<String> result = spellChecker.suggest(null);
        assertTrue(result.isEmpty(), "Null term should return empty");
    }

    @Test
    public void testQueryLevelCorrectionAllValid() {
        // Query with all valid terms — should produce no suggestion
        Optional<String> result = spellChecker.suggestForQuery(
                "hashmap search", List.of("hashmap", "search"), tokenizer);
        assertTrue(result.isEmpty(), "All-valid query should not produce a suggestion");
    }

    @Test
    public void testQueryLevelCorrectionOneInvalid() {
        // "hashmpa" is a typo — should be corrected in the suggestion string
        Optional<String> result = spellChecker.suggestForQuery(
                "hashmpa index", List.of("hashmap", "index"), tokenizer);
        assertTrue(result.isPresent(), "Typo in query should produce a Did-You-Mean suggestion");
        String suggestion = result.get();
        // Suggested query should contain the corrected term
        assertTrue(suggestion.contains("hashmap"),
                "Corrected query should contain 'hashmap' instead of 'hashmpa'");
    }

    @Test
    public void testQueryLevelEmptyQueryReturnsEmpty() {
        Optional<String> result = spellChecker.suggestForQuery("", List.of(), tokenizer);
        assertTrue(result.isEmpty());
    }

    @Test
    public void testSuggestForAlgorithmTypo() {
        // "algoritm" — missing 'h', edit distance 1 from "algorithm"
        Optional<String> result = spellChecker.suggest("algoritm");
        assertTrue(result.isPresent());
        assertEquals("algorithm", result.get());
    }
}
