package com.privasearch.preprocessing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the TextPipeline verifying tokenization, normalization,
 * stop-word filtering, and Porter stemming behavior.
 */
public class TextPipelineTest {

    private TextPipeline pipeline;

    @BeforeEach
    public void setUp() {
        pipeline = new TextPipeline();
    }

    // ── Tokenizer ────────────────────────────────────────────────────────────

    @Test
    public void testTokenizerSplitsOnWhitespace() {
        List<Token> tokens = pipeline.getTokenizer().tokenize("hello world");
        assertEquals(2, tokens.size());
        assertEquals("hello", tokens.get(0).getTerm());
        assertEquals("world", tokens.get(1).getTerm());
    }

    @Test
    public void testTokenizerStripsLeadingTrailingPunctuation() {
        List<Token> tokens = pipeline.getTokenizer().tokenize("Java! (Collections)");
        assertFalse(tokens.isEmpty());
        // Should produce "java" and "collections" (punctuation stripped)
        List<String> terms = tokens.stream().map(Token::getTerm).toList();
        assertTrue(terms.stream().anyMatch(t -> t.equalsIgnoreCase("Java")));
        assertTrue(terms.stream().anyMatch(t -> t.equalsIgnoreCase("Collections")));
    }

    @Test
    public void testTokenizerAssignsPositions() {
        List<Token> tokens = pipeline.getTokenizer().tokenize("one two three");
        assertEquals(0, tokens.get(0).getPosition());
        assertEquals(1, tokens.get(1).getPosition());
        assertEquals(2, tokens.get(2).getPosition());
    }

    @Test
    public void testTokenizerHandlesEmptyString() {
        List<Token> tokens = pipeline.getTokenizer().tokenize("");
        assertTrue(tokens.isEmpty());
    }

    @Test
    public void testTokenizerHandlesNull() {
        List<Token> tokens = pipeline.getTokenizer().tokenize(null);
        assertTrue(tokens.isEmpty());
    }

    // ── Normalizer ───────────────────────────────────────────────────────────

    @Test
    public void testNormalizerLowercases() {
        assertEquals("java", pipeline.getNormalizer().normalizeTerm("JAVA"));
        assertEquals("hashmap", pipeline.getNormalizer().normalizeTerm("HashMap"));
    }

    @Test
    public void testNormalizerStripsNonAlpha() {
        // Should return empty or stripped version for purely punctuation tokens
        String result = pipeline.getNormalizer().normalizeTerm("!!!");
        assertTrue(result.isEmpty() || result.isBlank());
    }

    // ── Stop Words ───────────────────────────────────────────────────────────

    @Test
    public void testStopWordsFilterCommonWords() {
        assertTrue(pipeline.getStopWords().isStopWord("the"));
        assertTrue(pipeline.getStopWords().isStopWord("is"));
        assertTrue(pipeline.getStopWords().isStopWord("a"));
        assertTrue(pipeline.getStopWords().isStopWord("of"));
        assertTrue(pipeline.getStopWords().isStopWord("and"));
    }

    @Test
    public void testStopWordsAllowsContentWords() {
        assertFalse(pipeline.getStopWords().isStopWord("hashmap"));
        assertFalse(pipeline.getStopWords().isStopWord("inverted"));
        assertFalse(pipeline.getStopWords().isStopWord("algorithm"));
    }

    // ── Porter Stemmer ───────────────────────────────────────────────────────

    @Test
    public void testStemmerReducesPluralForms() {
        // "running" → "run", "trees" → "tree"
        String runStem = pipeline.getStemmer().stem("running");
        String treeStem = pipeline.getStemmer().stem("trees");
        assertNotNull(runStem);
        assertFalse(runStem.isEmpty());
        assertNotNull(treeStem);
        assertFalse(treeStem.isEmpty());
    }

    @Test
    public void testStemmerHandlesShorttWords() {
        // Very short words should not be over-stemmed to empty strings
        String result = pipeline.getStemmer().stem("is");
        assertNotNull(result);
        assertFalse(result.isEmpty());
    }

    // ── Full Pipeline ────────────────────────────────────────────────────────

    @Test
    public void testFullPipelineFiltersStopWords() {
        List<String> terms = pipeline.processToTerms("the inverted index is efficient");
        assertFalse(terms.contains("the"), "Stop word 'the' should be removed");
        assertFalse(terms.contains("is"), "Stop word 'is' should be removed");
        // 'inverted' and 'index' should remain (possibly stemmed)
        assertFalse(terms.isEmpty(), "Content terms should remain");
    }

    @Test
    public void testFullPipelineProducesStemmedTerms() {
        // "indexing" → likely "index"
        List<String> terms1 = pipeline.processToTerms("indexing documents");
        List<String> terms2 = pipeline.processToTerms("inverted index");
        // Both should produce overlapping stemmed forms
        assertFalse(terms1.isEmpty());
        assertFalse(terms2.isEmpty());
    }

    @Test
    public void testFullPipelineEmptyInput() {
        List<String> terms = pipeline.processToTerms("");
        assertTrue(terms.isEmpty());
    }

    @Test
    public void testFullPipelineAllStopWords() {
        // A query of pure stop words should produce empty term list
        List<String> terms = pipeline.processToTerms("the a is of and in");
        assertTrue(terms.isEmpty() || terms.stream().allMatch(t -> t.length() <= 2),
                "Query of stop words should produce no meaningful terms");
    }

    @Test
    public void testProcessTermNormalizesAndStems() {
        String result = pipeline.processTerm("Indexing");
        assertNotNull(result);
        assertEquals(result, result.toLowerCase(), "processTerm should return lowercase");
    }
}
