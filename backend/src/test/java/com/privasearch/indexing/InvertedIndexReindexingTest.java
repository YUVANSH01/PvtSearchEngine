package com.privasearch.indexing;

import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class InvertedIndexReindexingTest {

    private InvertedIndex index;
    private TextPipeline pipeline;

    @BeforeEach
    public void setUp() {
        index = new InvertedIndex();
        pipeline = new TextPipeline();
    }

    @Test
    public void testReindexingReplacesPostingsWithoutDuplication() {
        IndexedDocument v1 = new IndexedDocument(
                1L,
                "https://example.com/doc1",
                "Java HashMap Basics",
                "HashMap overview",
                "Buckets",
                "HashMap is a fast hash table.",
                "example.com"
        );

        index.indexDocument(v1, pipeline);

        PostingList plOriginal = index.getPostings("hashmap");
        assertNotNull(plOriginal);
        Posting posting1 = plOriginal.getPosting(1L);
        assertNotNull(posting1);
        int initialTf = posting1.getTermFrequency();
        assertTrue(initialTf > 0);
        int initialTotalTokens = (int) index.getTotalTokens();

        // Now re-index with an updated document version containing "HashMap" once
        IndexedDocument v2 = new IndexedDocument(
                1L,
                "https://example.com/doc1",
                "Updated Java Map Guide",
                "General Map overview",
                "Maps",
                "HashMap is still useful.",
                "example.com"
        );

        index.indexDocument(v2, pipeline);

        // Term frequency must NOT accumulate or double
        PostingList plUpdated = index.getPostings("hashmap");
        assertNotNull(plUpdated);
        Posting posting2 = plUpdated.getPosting(1L);
        assertNotNull(posting2);

        // In v2, "hashmap" appears only once in the body, whereas in v1 it appeared in title, desc, and body
        assertTrue(posting2.getTermFrequency() < initialTf,
                "Re-indexed document should have fresh, non-accumulated term frequency");

        // Old terms that no longer exist in v2 (e.g. "bucket") should be removed from the index
        PostingList plOldTerm = index.getPostings("bucket");
        assertTrue(plOldTerm == null || !plOldTerm.containsDoc(1L),
                "Obsolete terms from old document version must be removed from postings list");

        // Document count must remain 1
        assertEquals(1, index.getTotalDocuments(), "Total documents count must not change on update");
    }

    @Test
    public void testExactPhraseOccurrencesAndPositionalLookup() {
        IndexedDocument doc = new IndexedDocument(
                10L,
                "https://example.com/search",
                "Binary Search Algorithm",
                "Overview of search algorithms",
                "Binary search basics; Time complexity",
                "A binary search algorithm divides the search interval in half repeatedly.",
                "example.com"
        );

        index.indexDocument(doc, pipeline);

        List<String> binarySearchPhrase = pipeline.processToTerms("binary search");
        int count = index.countPhraseOccurrences(10L, binarySearchPhrase);
        assertTrue(count >= 2, "Should find 'binary search' at least twice (in title/headings/body)");

        List<String> nonExistentPhrase = pipeline.processToTerms("binary interval");
        assertEquals(0, index.countPhraseOccurrences(10L, nonExistentPhrase),
                "Should find zero matches for non-adjacent words");
    }
}

