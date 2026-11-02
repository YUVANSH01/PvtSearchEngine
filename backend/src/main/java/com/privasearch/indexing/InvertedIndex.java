package com.privasearch.indexing;

import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import com.privasearch.preprocessing.Token;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe Positional Inverted Index.
 * Maps unique terms to postings lists, and tracks document metadata,
 * document lengths, and collection-wide statistics for BM25 and TF-IDF ranking.
 */
public class InvertedIndex {
    private static final Logger logger = LoggerFactory.getLogger(InvertedIndex.class);

    private final Map<String, PostingList> index = new ConcurrentHashMap<>();
    private final Map<Long, IndexedDocument> documents = new ConcurrentHashMap<>();
    private final Map<Long, Integer> documentLengths = new ConcurrentHashMap<>();
    private final AtomicLong totalTokens = new AtomicLong(0);

    /**
     * Indexes a document into the positional inverted index.
     * Extracts tokens from title, headings, description, and body fields,
     * maintaining field distinctions and token positions.
     */
    public void indexDocument(IndexedDocument doc, TextPipeline pipeline) {
        if (doc == null) return;
        long docId = doc.getId();

        // If replacing an existing document, subtract its old length
        Integer oldLength = documentLengths.get(docId);
        if (oldLength != null) {
            totalTokens.addAndGet(-oldLength);
        }

        int docTokenCount = 0;

        // 1. Index Title tokens
        List<Token> titleTokens = pipeline.process(doc.getTitle(), true, true);
        for (Token t : titleTokens) {
            recordTermOccurrence(t.getTerm(), docId, t.getPosition(), FieldType.TITLE);
            docTokenCount++;
        }

        // 2. Index Headings tokens
        List<Token> headingTokens = pipeline.process(doc.getHeadings(), true, true);
        for (Token t : headingTokens) {
            recordTermOccurrence(t.getTerm(), docId, t.getPosition(), FieldType.HEADING);
            docTokenCount++;
        }

        // 3. Index Description tokens
        List<Token> descTokens = pipeline.process(doc.getDescription(), true, true);
        for (Token t : descTokens) {
            recordTermOccurrence(t.getTerm(), docId, t.getPosition(), FieldType.DESCRIPTION);
            docTokenCount++;
        }

        // 4. Index Body Content tokens
        List<Token> bodyTokens = pipeline.process(doc.getContent(), true, true);
        for (Token t : bodyTokens) {
            recordTermOccurrence(t.getTerm(), docId, t.getPosition(), FieldType.BODY);
            docTokenCount++;
        }

        doc.setDocLength(docTokenCount);
        documentLengths.put(docId, docTokenCount);
        documents.put(docId, doc);
        totalTokens.addAndGet(docTokenCount);

        logger.debug("Indexed doc #{}: '{}' ({} tokens)", docId, doc.getTitle(), docTokenCount);
    }

    private void recordTermOccurrence(String term, long docId, int position, FieldType field) {
        if (term == null || term.isEmpty()) return;
        index.computeIfAbsent(term, PostingList::new).addOccurrence(docId, position, field);
    }

    public PostingList getPostings(String term) {
        if (term == null) return null;
        return index.get(term.toLowerCase());
    }

    public IndexedDocument getDocument(long docId) {
        return documents.get(docId);
    }

    public boolean hasDocumentWithUrl(String url) {
        if (url == null || url.isBlank()) return false;
        String trimmed = url.trim();
        return documents.values().stream()
                .anyMatch(d -> trimmed.equalsIgnoreCase(d.getUrl()));
    }

    public boolean hasDocumentWithTitle(String title) {
        if (title == null || title.isBlank()) return false;
        String trimmed = title.trim();
        return documents.values().stream()
                .anyMatch(d -> trimmed.equalsIgnoreCase(d.getTitle()));
    }

    public Map<Long, IndexedDocument> getAllDocuments() {
        return Collections.unmodifiableMap(documents);
    }

    public int getDocumentLength(long docId) {
        return documentLengths.getOrDefault(docId, 0);
    }

    public int getTotalDocuments() {
        return documents.size();
    }

    public int getVocabularySize() {
        return index.size();
    }

    public long getTotalTokens() {
        return totalTokens.get();
    }

    public double getAverageDocumentLength() {
        int docCount = documents.size();
        if (docCount == 0) return 0.0;
        return (double) totalTokens.get() / docCount;
    }

    public Set<String> getVocabulary() {
        return Collections.unmodifiableSet(index.keySet());
    }

    public IndexStats getStats() {
        return new IndexStats(
                getTotalDocuments(),
                getVocabularySize(),
                getTotalTokens(),
                getAverageDocumentLength(),
                System.currentTimeMillis()
        );
    }

    public void clear() {
        index.clear();
        documents.clear();
        documentLengths.clear();
        totalTokens.set(0);
    }

    /**
     * Removes a single document from the index by its ID.
     * Iterates over all posting lists and strips any postings referencing this document.
     * Removes the posting list entry entirely if it becomes empty.
     *
     * @param docId the ID of the document to remove
     * @return true if the document existed and was removed, false if not found
     */
    public boolean removeDocument(long docId) {
        IndexedDocument doc = documents.remove(docId);
        if (doc == null) {
            return false;
        }

        Integer len = documentLengths.remove(docId);
        if (len != null) {
            totalTokens.addAndGet(-len);
        }

        // Remove this docId from every posting list; clean up empty lists
        index.entrySet().removeIf(entry -> {
            entry.getValue().removeDoc(docId);
            return entry.getValue().isEmpty();
        });

        logger.info("Removed document #{}: '{}'", docId, doc.getTitle());
        return true;
    }
}
