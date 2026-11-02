package com.privasearch.indexing;

import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class InvertedIndexTest {

    private InvertedIndex index;
    private TextPipeline pipeline;

    @BeforeEach
    public void setUp() {
        index = new InvertedIndex();
        pipeline = new TextPipeline();
    }

    @Test
    public void testIndexSingleDocument() {
        IndexedDocument doc = new IndexedDocument(
                1L,
                "https://example.com/doc1",
                "Java Hash Map",
                "Overview of hash map",
                "Headings here",
                "A hash map provides constant time lookup in Java.",
                "example.com"
        );

        index.indexDocument(doc, pipeline);

        assertEquals(1, index.getTotalDocuments());
        assertTrue(index.getVocabularySize() > 0);
        assertTrue(index.getTotalTokens() > 0);
        assertEquals(index.getTotalTokens(), index.getAverageDocumentLength());

        // Test stemmed term lookup ('hash', 'map', 'java')
        PostingList hashPostings = index.getPostings("hash");
        assertNotNull(hashPostings);
        assertEquals(1, hashPostings.getDocFrequency());

        Posting p = hashPostings.getPosting(1L);
        assertNotNull(p);
        assertTrue(p.getTermFrequency() >= 2);
        assertTrue(p.getTitleFrequency() >= 1);
        assertTrue(p.getBodyFrequency() >= 1);
    }

    @Test
    public void testMultipleDocumentsAndVocabulary() {
        IndexedDocument doc1 = new IndexedDocument(1L, "https://example.com/1", "Java Collections", "desc", "", "HashMap and set in Java", "example.com");
        IndexedDocument doc2 = new IndexedDocument(2L, "https://example.com/2", "Python Dictionaries", "desc", "", "Dictionaries and set in Python", "example.com");

        index.indexDocument(doc1, pipeline);
        index.indexDocument(doc2, pipeline);

        assertEquals(2, index.getTotalDocuments());

        // 'java' should only appear in doc 1
        PostingList javaPostings = index.getPostings("java");
        assertNotNull(javaPostings);
        assertEquals(1, javaPostings.getDocFrequency());
        assertTrue(javaPostings.containsDoc(1L));
        assertFalse(javaPostings.containsDoc(2L));

        // 'python' should only appear in doc 2
        PostingList pythonPostings = index.getPostings("python");
        assertNotNull(pythonPostings);
        assertEquals(1, pythonPostings.getDocFrequency());
        assertTrue(pythonPostings.containsDoc(2L));
        assertFalse(pythonPostings.containsDoc(1L));

        // 'set' appears in both doc 1 and doc 2
        PostingList setPostings = index.getPostings("set");
        assertNotNull(setPostings);
        assertEquals(2, setPostings.getDocFrequency());
    }
}
