package com.privasearch.ranking;

import java.util.*;

/**
 * Result of relevance ranking for a single candidate document.
 * Records the overall score, the matched query terms, and the exact contribution
 * of each individual term to provide transparency in Search Engine Internals.
 */
public class ScoredDocument implements Comparable<ScoredDocument> {
    private final long docId;
    private final double score;
    private final Map<String, Double> termScores;
    private final List<String> matchedTerms;

    public ScoredDocument(long docId, double score, Map<String, Double> termScores) {
        this.docId = docId;
        this.score = score;
        this.termScores = termScores != null ? Collections.unmodifiableMap(new LinkedHashMap<>(termScores)) : Collections.emptyMap();
        this.matchedTerms = termScores != null ? Collections.unmodifiableList(new ArrayList<>(termScores.keySet())) : Collections.emptyList();
    }

    public long getDocId() {
        return docId;
    }

    public double getScore() {
        return score;
    }

    public Map<String, Double> getTermScores() {
        return termScores;
    }

    public List<String> getMatchedTerms() {
        return matchedTerms;
    }

    @Override
    public int compareTo(ScoredDocument other) {
        // Natural ordering: descending score (higher score first)
        return Double.compare(other.score, this.score);
    }

    @Override
    public String toString() {
        return "ScoredDocument{" +
                "docId=" + docId +
                ", score=" + String.format("%.4f", score) +
                ", terms=" + matchedTerms +
                '}';
    }
}
