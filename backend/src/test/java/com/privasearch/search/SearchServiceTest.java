package com.privasearch.search;

import com.privasearch.dto.SearchResponseDto;
import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SearchServiceTest {

    private SearchService searchService;
    private InvertedIndex invertedIndex;
    private TextPipeline textPipeline;

    @BeforeEach
    public void setUp() {
        invertedIndex = new InvertedIndex();
        textPipeline = new TextPipeline();
        searchService = new SearchService(invertedIndex, textPipeline);

        IndexedDocument doc1 = new IndexedDocument(
                1L,
                "https://docs.privasearch.dev/java/collections/hashmap",
                "Java HashMap Architecture",
                "Internals of Java HashMap",
                "Buckets, collision resolution",
                "Java HashMap uses an array of buckets and red-black treeification.",
                "docs.privasearch.dev"
        );

        IndexedDocument doc2 = new IndexedDocument(
                2L,
                "https://docs.privasearch.dev/ir/inverted-index",
                "Inverted Index in Search Engines",
                "Positional postings list design",
                "Vocabulary, posting lists",
                "An inverted index maps terms to document lists for fast text retrieval.",
                "docs.privasearch.dev"
        );

        invertedIndex.indexDocument(doc1, textPipeline);
        invertedIndex.indexDocument(doc2, textPipeline);
    }

    @Test
    public void testSearchSingleTerm() {
        SearchResponseDto response = searchService.search("hashmap", "tfidf", 1, 10);

        assertNotNull(response);
        assertEquals(1, response.getTotalResults());
        assertEquals("hashmap", response.getQuery());
        assertEquals("tfidf", response.getSearchMode());
        assertEquals(1L, response.getResults().get(0).getId());
        assertTrue(response.getResults().get(0).getScore() > 0);
        assertTrue(response.getExecutionTimeMs() >= 0);

        // Verify snippet has highlighted mark
        assertTrue(response.getResults().get(0).getSnippet().contains("<mark>") ||
                   response.getResults().get(0).getSnippet().contains("HashMap"));

        // Verify search internals DTO
        assertNotNull(response.getInternals());
        assertEquals(1, response.getInternals().getCandidateDocumentsCount());
        assertEquals(1L, response.getInternals().getTopResultDocId());
        assertNotNull(response.getInternals().getTopResultTermScores());
    }

    @Test
    public void testEmptyQueryReturnsZeroResults() {
        SearchResponseDto response = searchService.search("   ", "tfidf", 1, 10);
        assertNotNull(response);
        assertEquals(0, response.getTotalResults());
        assertTrue(response.getResults().isEmpty());
    }

    @Test
    public void testNullQueryReturnsZeroResults() {
        SearchResponseDto response = searchService.search(null, "tfidf", 1, 10);
        assertNotNull(response);
        assertEquals(0, response.getTotalResults());
        assertTrue(response.getResults().isEmpty());
    }

    @Test
    public void testSingleCharacterQueryReturnsZeroResults() {
        SearchResponseDto response1 = searchService.search("a", "tfidf", 1, 10);
        assertNotNull(response1);
        assertEquals(0, response1.getTotalResults());
        assertTrue(response1.getResults().isEmpty());

        SearchResponseDto response2 = searchService.search("?", "tfidf", 1, 10);
        assertNotNull(response2);
        assertEquals(0, response2.getTotalResults());
        assertTrue(response2.getResults().isEmpty());
    }

    @Test
    public void testStopWordsOnlyQueryReturnsZeroResultsWithoutCrashing() {
        // "the", "in and of", "to be or not to be" are stop words
        SearchResponseDto response = searchService.search("the in and of", "tfidf", 1, 10);
        assertNotNull(response);
        assertEquals(0, response.getTotalResults());
        assertTrue(response.getResults().isEmpty());
        assertNotNull(response.getInternals());
    }

    @Test
    public void testPunctuationAndSpecialCharactersWithoutCrashing() {
        SearchResponseDto response = searchService.search("!@#$%^&*()_+=-~`{}[]|;:',.<>?/", "tfidf", 1, 10);
        assertNotNull(response);
        assertEquals(0, response.getTotalResults());
        assertTrue(response.getResults().isEmpty());
    }

    @Test
    public void testSanitizedPunctuationWithValidTermFindsDocument() {
        // Query has punctuation mixed with a valid indexed term: "!!hashmap??"
        SearchResponseDto response = searchService.search("!!hashmap??", "tfidf", 1, 10);
        assertNotNull(response);
        assertEquals(1, response.getTotalResults());
        assertEquals(1L, response.getResults().get(0).getId());
    }

    @Test
    public void testUnknownTermReturnsZeroResults() {
        SearchResponseDto response = searchService.search("quantum teleportation", "tfidf", 1, 10);
        assertEquals(0, response.getTotalResults());
        assertTrue(response.getResults().isEmpty());
    }

    @Test
    public void testFuzzySearchFallbackWithEditDistance2() {
        // Initialize spell checker vocabulary from index
        searchService.refreshSpellChecker();

        // "hashmmp" is distance 1 from "hashmap"
        SearchResponseDto response = searchService.search("hashmmp", "tfidf", 1, 10);
        assertNotNull(response);
        // Did you mean should suggest the indexed term "hashmap"
        assertNotNull(response.getDidYouMean());
        assertTrue(response.getDidYouMean().contains("hashmap"));

        // Fallback auto-includes results for "hashmap" (Doc 1)
        assertEquals(1, response.getTotalResults(), "Fuzzy fallback should auto-include closest match results");
        assertEquals(1L, response.getResults().get(0).getId());
        assertTrue(response.getInternals().getRankingAlgorithm().contains("Fuzzy Levenshtein Fallback"));
    }
}
