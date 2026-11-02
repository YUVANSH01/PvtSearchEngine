package com.privasearch.ranking;

import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class TfIdfRankerTest {

    private InvertedIndex index;
    private TextPipeline pipeline;
    private TfIdfRanker ranker;
    private FieldWeights weights;

    @BeforeEach
    public void setUp() {
        index = new InvertedIndex();
        pipeline = new TextPipeline();
        ranker = new TfIdfRanker();
        weights = new FieldWeights(3.0, 2.0, 1.5, 1.0);
    }

    @Test
    public void testFieldWeightBoosting() {
        // Doc 1 has "consensus" in the title
        IndexedDocument doc1 = new IndexedDocument(
                1L, "https://example.com/raft", "Distributed Consensus Protocols",
                "Summary", "", "Raft is an algorithm.", "example.com"
        );
        // Doc 2 only mentions "consensus" in the body text
        IndexedDocument doc2 = new IndexedDocument(
                2L, "https://example.com/networking", "Computer Networking Overview",
                "Summary", "", "Distributed nodes often need consensus.", "example.com"
        );

        index.indexDocument(doc1, pipeline);
        index.indexDocument(doc2, pipeline);

        List<String> queryTerms = pipeline.processToTerms("consensus");
        List<ScoredDocument> results = ranker.rank(queryTerms, index, weights, 10);

        assertEquals(2, results.size());
        // Doc 1 must be ranked higher because title match has weight 3.0 vs body weight 1.0
        assertEquals(1L, results.get(0).getDocId(), "Document with title match should rank first");
        assertTrue(results.get(0).getScore() > results.get(1).getScore());
    }

    @Test
    public void testTopKLimit() {
        for (int i = 1; i <= 20; i++) {
            IndexedDocument doc = new IndexedDocument(
                    (long) i, "https://example.com/" + i, "Title " + i,
                    "desc", "", "Java programming language tutorial " + i, "example.com"
            );
            index.indexDocument(doc, pipeline);
        }

        List<String> queryTerms = List.of("java");
        List<ScoredDocument> top5 = ranker.rank(queryTerms, index, weights, 5);

        assertEquals(5, top5.size());
        // Verify scores are in non-increasing order
        for (int i = 0; i < top5.size() - 1; i++) {
            assertTrue(top5.get(i).getScore() >= top5.get(i + 1).getScore());
        }
    }
}
