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
    private final Set<String> rawVocabulary = ConcurrentHashMap.newKeySet();

    /**
     * Indexes a document into the positional inverted index.
     * Extracts tokens from title, headings, description, and body fields,
     * maintaining field distinctions and token positions.
     *
     * If a document with the same ID already exists, its previous postings,
     * length, and token counts are completely and atomically purged before
     * indexing the updated version to avoid duplicate postings or corrupted TF.
     */
    public synchronized void indexDocument(IndexedDocument doc, TextPipeline pipeline) {
        if (doc == null) return;
        long docId = doc.getId();

        // 1. Re-indexing safety: completely remove old document postings if present
        if (documents.containsKey(docId)) {
            removeDocument(docId);
        }

        int docTokenCount = 0;
        int currentPosOffset = 0;
        final int FIELD_GAP = 100; // Inter-field gap to prevent cross-field false phrase matches

        // 2. Index Title tokens
        List<Token> titleTokens = pipeline.process(doc.getTitle(), true, true);
        for (Token t : titleTokens) {
            recordTermOccurrence(t.getTerm(), docId, currentPosOffset + t.getPosition(), FieldType.TITLE);
            docTokenCount++;
        }
        currentPosOffset += titleTokens.size() + FIELD_GAP;

        // 3. Index Headings tokens
        List<Token> headingTokens = pipeline.process(doc.getHeadings(), true, true);
        for (Token t : headingTokens) {
            recordTermOccurrence(t.getTerm(), docId, currentPosOffset + t.getPosition(), FieldType.HEADING);
            docTokenCount++;
        }
        currentPosOffset += headingTokens.size() + FIELD_GAP;

        // 4. Index Description tokens
        List<Token> descTokens = pipeline.process(doc.getDescription(), true, true);
        for (Token t : descTokens) {
            recordTermOccurrence(t.getTerm(), docId, currentPosOffset + t.getPosition(), FieldType.DESCRIPTION);
            docTokenCount++;
        }
        currentPosOffset += descTokens.size() + FIELD_GAP;

        // 5. Index Body Content tokens
        List<Token> bodyTokens = pipeline.process(doc.getContent(), true, true);
        for (Token t : bodyTokens) {
            recordTermOccurrence(t.getTerm(), docId, currentPosOffset + t.getPosition(), FieldType.BODY);
            docTokenCount++;
        }

        // 6. Track unstemmed vocabulary for high-quality, human-readable spelling suggestions
        for (String fieldText : List.of(
                Objects.toString(doc.getTitle(), ""),
                Objects.toString(doc.getHeadings(), ""),
                Objects.toString(doc.getDescription(), ""),
                Objects.toString(doc.getContent(), ""))) {
            if (!fieldText.isBlank()) {
                for (Token raw : pipeline.process(fieldText, false, true)) {
                    if (raw.getTerm().length() >= 3) {
                        rawVocabulary.add(raw.getTerm().toLowerCase(Locale.ROOT));
                    }
                }
            }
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

    public Set<String> getRawVocabulary() {
        return Collections.unmodifiableSet(rawVocabulary);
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

    public synchronized void clear() {
        index.clear();
        documents.clear();
        documentLengths.clear();
        rawVocabulary.clear();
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
    public synchronized boolean removeDocument(long docId) {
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

    /**
     * Evaluates exact consecutive phrase occurrences for a document using positional indexes.
     *
     * @param docId       the document identifier to evaluate
     * @param phraseTerms the list of processed (normalized/stemmed) phrase terms in strict sequence
     * @return count of exact phrase matches in the document
     */
    public int countPhraseOccurrences(long docId, List<String> phraseTerms) {
        if (phraseTerms == null || phraseTerms.isEmpty()) return 0;
        if (phraseTerms.size() == 1) {
            PostingList pl = getPostings(phraseTerms.get(0));
            if (pl == null) return 0;
            Posting p = pl.getPosting(docId);
            return p != null ? p.getTermFrequency() : 0;
        }

        List<Posting> termPostings = new ArrayList<>(phraseTerms.size());
        for (String term : phraseTerms) {
            PostingList pl = getPostings(term);
            if (pl == null) return 0;
            Posting p = pl.getPosting(docId);
            if (p == null) return 0;
            termPostings.add(p);
        }

        List<Integer> firstPositions = termPostings.get(0).getPositions();
        if (firstPositions.isEmpty()) return 0;

        int matches = 0;
        for (int pos : firstPositions) {
            boolean validPhrase = true;
            for (int i = 1; i < phraseTerms.size(); i++) {
                int expectedPos = pos + i;
                List<Integer> nextPositions = termPostings.get(i).getPositions();
                if (Collections.binarySearch(nextPositions, expectedPos) < 0) {
                    validPhrase = false;
                    break;
                }
            }
            if (validPhrase) {
                matches++;
            }
        }
        return matches;
    }

    /**
     * Convenience method returning whether a document contains the exact phrase.
     */
    public boolean containsPhrase(long docId, List<String> phraseTerms) {
        return countPhraseOccurrences(docId, phraseTerms) > 0;
    }
}
