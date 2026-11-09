package com.privasearch.search;

import com.privasearch.dto.SearchResponseDto;
import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PhraseSearchTest {

    private SearchService searchService;
    private InvertedIndex invertedIndex;
    private TextPipeline textPipeline;

    @BeforeEach
    public void setUp() {
        invertedIndex = new InvertedIndex();
        textPipeline = new TextPipeline();
        searchService = new SearchService(invertedIndex, textPipeline);

        // Document 1 has the exact phrase "binary search" together
        IndexedDocument doc1 = new IndexedDocument(
                1L,
                "https://example.com/binary-search",
                "Binary Search Algorithm In Java",
                "Guide to binary search and divide and conquer.",
                "Binary Search; Logarithmic Time Complexity",
                "The binary search algorithm is an efficient way to find elements in a sorted array in O(log N) time.",
                "example.com"
        );

        // Document 2 has both words "binary" and "search", but separated in different contexts
        IndexedDocument doc2 = new IndexedDocument(
                2L,
                "https://example.com/other",
                "Binary Files and Linear Search Techniques",
                "How to parse binary headers and search text sequentially.",
                "Binary file decoding; Linear search",
                "We read binary formats byte by byte. Then we search the memory buffer for matching characters.",
                "example.com"
        );

        invertedIndex.indexDocument(doc1, textPipeline);
        invertedIndex.indexDocument(doc2, textPipeline);
    }

    @Test
    public void testExclusivePhraseQueryRanksExactPhraseFirst() {
        SearchResponseDto response = searchService.search("\"binary search\"", "bm25", 1, 10);

        assertNotNull(response);
        assertFalse(response.getResults().isEmpty(), "Should find matches for phrase query");
        // Document 1 has the exact phrase "binary search" and should be at the top
        assertEquals(1L, response.getResults().get(0).getId(), "Doc 1 with exact phrase should rank highest");
        assertTrue(response.getResults().get(0).getTermScores().containsKey("phrase_match_boost"),
                "Phrase match boost should be recorded in transparency term breakdown");
    }

    @Test
    public void testMixedQueryBoostsExactPhraseOverUnrelatedOrder() {
        SearchResponseDto response = searchService.search("\"binary search\" algorithm", "bm25", 1, 10);

        assertNotNull(response);
        assertEquals(1L, response.getResults().get(0).getId(),
                "Doc 1 containing exact phrase must rank above Doc 2");
        assertTrue(response.getResults().get(0).getScore() > response.getResults().get(1).getScore());
    }
}

