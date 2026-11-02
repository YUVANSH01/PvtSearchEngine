package com.privasearch.ranking;

import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BM25Ranker verifying scoring correctness, ranking order,
 * document length normalization, and edge case handling.
 */
public class BM25RankerTest {

    private InvertedIndex index;
    private TextPipeline pipeline;
    private BM25Ranker ranker;
    private FieldWeights weights;

    @BeforeEach
    public void setUp() {
        index = new InvertedIndex();
        pipeline = new TextPipeline();
        ranker = new BM25Ranker();
        weights = new FieldWeights();

        // Short doc: mentions "hashmap" twice
        IndexedDocument doc1 = new IndexedDocument(
                1L, "https://example.com/1",
                "Java HashMap Guide",
                "Overview of HashMap",
                "HashMap internals",
                "HashMap uses hash buckets. HashMap is fast.",
                "example.com"
        );

        // Long doc: mentions "hashmap" once but has much more text
        IndexedDocument doc2 = new IndexedDocument(
                2L, "https://example.com/2",
                "Complete Java Collections Overview",
                "All Java collections: list, set, map, queue, deque",
                "Lists; Sets; Maps; Queues",
                "Java provides many collection types including ArrayList, LinkedList, HashSet, TreeSet, HashMap, TreeMap, PriorityQueue, ArrayDeque and many more utility classes for working with groups of objects efficiently.",
                "example.com"
        );

        // Unrelated doc: no "hashmap" at all
        IndexedDocument doc3 = new IndexedDocument(
                3L, "https://example.com/3",
                "Python Dictionaries and Data Structures",
                "Python dict internals",
                "dict, set, list",
                "Python dictionaries are implemented as hash tables providing O(1) average lookup.",
                "example.com"
        );

        index.indexDocument(doc1, pipeline);
        index.indexDocument(doc2, pipeline);
        index.indexDocument(doc3, pipeline);
    }

    @Test
    public void testBM25ReturnsCorrectName() {
        assertEquals("bm25", ranker.getName());
    }

    @Test
    public void testBM25ScoresPositiveForMatchingDocs() {
        List<ScoredDocument> results = ranker.rank(List.of("hashmap"), index, weights, 10);

        assertFalse(results.isEmpty(), "Should find matching documents");
        for (ScoredDocument sd : results) {
            assertTrue(sd.getScore() > 0, "All BM25 scores should be positive");
        }
    }

    @Test
    public void testBM25RanksHigherFrequencyDocFirst() {
        // doc1 has "hashmap" in title + heading + body (higher weight),
        // doc2 has "hashmap" once in a long body — doc1 should rank higher
        List<ScoredDocument> results = ranker.rank(List.of("hashmap"), index, weights, 10);

        assertFalse(results.isEmpty());
        // First result should be doc1 (field-boosted, shorter doc, more occurrences)
        assertEquals(1L, results.get(0).getDocId(),
                "Doc with more focused term occurrence should rank first");
    }

    @Test
    public void testBM25ExcludesNonMatchingDocs() {
        List<ScoredDocument> results = ranker.rank(List.of("hashmap"), index, weights, 10);
        boolean hasDoc3 = results.stream().anyMatch(sd -> sd.getDocId() == 3L);
        assertFalse(hasDoc3, "Doc with no 'hashmap' term should not appear in results");
    }

    @Test
    public void testBM25EmptyQueryReturnsEmpty() {
        List<ScoredDocument> results = ranker.rank(List.of(), index, weights, 10);
        assertTrue(results.isEmpty());
    }

    @Test
    public void testBM25OOVTermReturnsEmpty() {
        List<ScoredDocument> results = ranker.rank(List.of("quantumteleportation"), index, weights, 10);
        assertTrue(results.isEmpty());
    }

    @Test
    public void testBM25MultiTermScoresCombine() {
        List<ScoredDocument> results = ranker.rank(List.of("java", "hashmap"), index, weights, 10);
        assertFalse(results.isEmpty());

        // Multi-term query: matched terms should be recorded
        ScoredDocument top = results.get(0);
        assertFalse(top.getMatchedTerms().isEmpty(), "Matched terms should not be empty");
        assertFalse(top.getTermScores().isEmpty(), "Term scores breakdown should not be empty");
    }

    @Test
    public void testBM25RespectsTopKLimit() {
        // With 3 docs indexing "java", we should get at most 2 results
        List<ScoredDocument> resultsK2 = ranker.rank(List.of("java"), index, weights, 2);
        assertTrue(resultsK2.size() <= 2, "Should respect topK limit");
    }

    @Test
    public void testBM25ScoresDescendingOrder() {
        List<ScoredDocument> results = ranker.rank(List.of("java", "hashmap"), index, weights, 10);
        for (int i = 1; i < results.size(); i++) {
            assertTrue(results.get(i - 1).getScore() >= results.get(i).getScore(),
                    "Results should be in descending score order");
        }
    }

    @Test
    public void testBM25WithEmptyIndex() {
        InvertedIndex emptyIndex = new InvertedIndex();
        List<ScoredDocument> results = ranker.rank(List.of("hashmap"), emptyIndex, weights, 10);
        assertTrue(results.isEmpty(), "Empty index should return no results");
    }

    @Test
    public void testBM25CustomParameters() {
        // k1=0 means pure IDF (no TF influence) — scores should still be positive
        BM25Ranker purIdfRanker = new BM25Ranker(0.0, 0.0);
        List<ScoredDocument> results = purIdfRanker.rank(List.of("hashmap"), index, weights, 10);
        assertFalse(results.isEmpty());
        for (ScoredDocument sd : results) {
            assertTrue(sd.getScore() > 0);
        }
    }
}
