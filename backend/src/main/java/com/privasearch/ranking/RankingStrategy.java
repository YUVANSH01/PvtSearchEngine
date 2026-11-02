package com.privasearch.ranking;

import com.privasearch.indexing.InvertedIndex;

import java.util.List;

/**
 * Strategy interface for information retrieval ranking algorithms.
 * Allows seamless switching between TF-IDF (baseline) and Okapi BM25 (primary).
 */
public interface RankingStrategy {

    /**
     * Unique identifier of this ranking strategy (e.g., "tfidf", "bm25").
     */
    String getName();

    /**
     * Ranks documents matching the query terms using the inverted index,
     * applying field-based weighting and returning the top-K highest scoring documents.
     *
     * @param queryTerms list of preprocessed, normalized query terms
     * @param index      the populated inverted index
     * @param weights    field boosting weights
     * @param topK       maximum number of documents to return
     * @return list of scored documents ordered by descending relevance
     */
    List<ScoredDocument> rank(List<String> queryTerms, InvertedIndex index, FieldWeights weights, int topK);
}
