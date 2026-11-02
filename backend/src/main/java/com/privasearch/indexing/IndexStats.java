package com.privasearch.indexing;

/**
 * Snapshot of inverted index statistics for ranking calculations and monitoring.
 */
public class IndexStats {
    private final int totalDocuments;
    private final int vocabularySize;
    private final long totalTokens;
    private final double averageDocumentLength;
    private final long lastUpdated;

    public IndexStats(int totalDocuments, int vocabularySize, long totalTokens, double averageDocumentLength, long lastUpdated) {
        this.totalDocuments = totalDocuments;
        this.vocabularySize = vocabularySize;
        this.totalTokens = totalTokens;
        this.averageDocumentLength = averageDocumentLength;
        this.lastUpdated = lastUpdated;
    }

    public int getTotalDocuments() {
        return totalDocuments;
    }

    public int getVocabularySize() {
        return vocabularySize;
    }

    public long getTotalTokens() {
        return totalTokens;
    }

    public double getAverageDocumentLength() {
        return averageDocumentLength;
    }

    public long getLastUpdated() {
        return lastUpdated;
    }

    @Override
    public String toString() {
        return "IndexStats{" +
                "docs=" + totalDocuments +
                ", vocab=" + vocabularySize +
                ", tokens=" + totalTokens +
                ", avgdl=" + String.format("%.2f", averageDocumentLength) +
                '}';
    }
}
