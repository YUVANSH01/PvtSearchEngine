package com.privasearch.indexing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe postings list for a single term in the inverted index.
 * Maps document IDs to their respective Posting metadata.
 */
public class PostingList {
    private final String term;
    private final Map<Long, Posting> postings;

    public PostingList(String term) {
        this.term = term;
        this.postings = new ConcurrentHashMap<>();
    }

    /**
     * Adds an occurrence of the term in a document at a specific position and field.
     */
    public void addOccurrence(long docId, int position, FieldType field) {
        postings.computeIfAbsent(docId, Posting::new).addOccurrence(position, field);
    }

    public String getTerm() {
        return term;
    }

    /**
     * Document Frequency: the number of documents in which this term appears.
     */
    public int getDocFrequency() {
        return postings.size();
    }

    public Posting getPosting(long docId) {
        return postings.get(docId);
    }

    public List<Posting> getAllPostings() {
        return Collections.unmodifiableList(new ArrayList<>(postings.values()));
    }

    public boolean containsDoc(long docId) {
        return postings.containsKey(docId);
    }

    /**
     * Removes all postings for the given document from this list.
     */
    public void removeDoc(long docId) {
        postings.remove(docId);
    }

    /**
     * Returns true when no documents reference this term.
     */
    public boolean isEmpty() {
        return postings.isEmpty();
    }
}
