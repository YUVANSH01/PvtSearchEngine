package com.privasearch.ranking;

import com.privasearch.indexing.InvertedIndex;
import com.privasearch.indexing.Posting;
import com.privasearch.indexing.PostingList;

import java.util.*;

/**
 * Okapi BM25 probabilistic ranking algorithm.
 *
 * Mathematical Formulation:
 * BM25(d, Q) = sum_{t in Q} [ IDF(t) * (f_weighted(t,d) * (k1 + 1)) / (f_weighted(t,d) + k1 * (1 - b + b * |d| / avgdl)) ]
 *
 * Where:
 *   IDF(t)  = ln((N - DF(t) + 0.5) / (DF(t) + 0.5) + 1)  [Robertson-Sparck Jones IDF variant]
 *   f_weighted(t, d) = field-boosted term frequency using FieldWeights
 *   k1      = 1.5   — term frequency saturation parameter (0 = pure IDF, higher = more TF influence)
 *   b       = 0.75  — document length normalization (0 = no normalization, 1 = full normalization)
 *   avgdl   = average document length across corpus
 *
 * BM25 improves on TF-IDF by:
 *   1. Asymptotic TF saturation (repeated terms contribute diminishing marginal returns)
 *   2. Document-length normalization (longer docs are penalized for containing terms by coincidence)
 *
 * Uses a Min-Heap of size K for O(D log K) top-K retrieval efficiency.
 */
public class BM25Ranker implements RankingStrategy {

    /** Term frequency saturation. k1=1.5 is a common default for medium corpora. */
    private final double k1;

    /** Document length normalization factor. b=0.75 is the standard Okapi BM25 default. */
    private final double b;

    public BM25Ranker() {
        this(1.5, 0.75);
    }

    public BM25Ranker(double k1, double b) {
        this.k1 = k1;
        this.b = b;
    }

    @Override
    public String getName() {
        return "bm25";
    }

    @Override
    public List<ScoredDocument> rank(List<String> queryTerms, InvertedIndex index, FieldWeights weights, int topK) {
        if (queryTerms == null || queryTerms.isEmpty() || index.getTotalDocuments() == 0) {
            return Collections.emptyList();
        }

        int totalDocs = index.getTotalDocuments();
        double avgdl = index.getAverageDocumentLength();
        if (avgdl <= 0) avgdl = 1.0;

        // Candidate document ID -> Map<Term, TermScore>
        Map<Long, Map<String, Double>> candidateScores = new HashMap<>();

        for (String term : queryTerms) {
            PostingList postings = index.getPostings(term);
            if (postings == null || postings.getDocFrequency() == 0) {
                continue;
            }

            int df = postings.getDocFrequency();
            // Robertson-Sparck Jones IDF: ln((N - df + 0.5) / (df + 0.5) + 1)
            // The +1 ensures IDF is always positive even when df == N
            double idf = Math.log((totalDocs - df + 0.5) / (df + 0.5) + 1.0);

            for (Posting p : postings.getAllPostings()) {
                long docId = p.getDocId();

                // Field-weighted term frequency
                double weightedTf =
                        weights.getTitleWeight()       * p.getTitleFrequency() +
                        weights.getHeadingWeight()     * p.getHeadingFrequency() +
                        weights.getDescriptionWeight() * p.getDescriptionFrequency() +
                        weights.getBodyWeight()        * p.getBodyFrequency();

                if (weightedTf <= 0) continue;

                // Document length normalization
                int docLen = index.getDocumentLength(docId);
                double normalizedLen = (docLen > 0) ? (double) docLen / avgdl : 1.0;

                // BM25 term score: IDF * (tf * (k1+1)) / (tf + k1 * (1 - b + b * dl/avgdl))
                double bm25Tf = (weightedTf * (k1 + 1.0)) /
                                (weightedTf + k1 * (1.0 - b + b * normalizedLen));
                double termScore = idf * bm25Tf;

                candidateScores.computeIfAbsent(docId, id -> new HashMap<>()).put(term, termScore);
            }
        }

        if (candidateScores.isEmpty()) {
            return Collections.emptyList();
        }

        // Min-Heap of size topK: root has lowest score among top-K
        PriorityQueue<ScoredDocument> minHeap =
                new PriorityQueue<>(Comparator.comparingDouble(ScoredDocument::getScore));

        for (Map.Entry<Long, Map<String, Double>> entry : candidateScores.entrySet()) {
            long docId = entry.getKey();
            Map<String, Double> termBreakdown = entry.getValue();

            double totalScore = termBreakdown.values().stream().mapToDouble(Double::doubleValue).sum();
            ScoredDocument scoredDoc = new ScoredDocument(docId, totalScore, termBreakdown);

            if (minHeap.size() < topK) {
                minHeap.offer(scoredDoc);
            } else if (totalScore > minHeap.peek().getScore()) {
                minHeap.poll();
                minHeap.offer(scoredDoc);
            }
        }

        List<ScoredDocument> results = new ArrayList<>(minHeap);
        results.sort(Comparator.naturalOrder()); // descending by score (natural ordering)
        return results;
    }
}
