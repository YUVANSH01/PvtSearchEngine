package com.privasearch.ranking;

import com.privasearch.indexing.InvertedIndex;
import com.privasearch.indexing.Posting;
import com.privasearch.indexing.PostingList;

import java.util.*;

/**
 * Classical Term Frequency - Inverse Document Frequency (TF-IDF) ranking algorithm.
 * Serves as the educational baseline ranking implementation.
 *
 * Mathematical Formulation:
 * TF(t, d)  = 1 + ln(f_weighted(t, d)) if f_weighted > 0, else 0
 * IDF(t)    = ln(1 + N / DF(t))
 * Score(d, Q) = sum_{t in Q} (TF(t, d) * IDF(t))
 *
 * Employs a Min-Heap (PriorityQueue) of size K for optimal O(D log K) top-K retrieval.
 */
public class TfIdfRanker implements RankingStrategy {

    @Override
    public String getName() {
        return "tfidf";
    }

    @Override
    public List<ScoredDocument> rank(List<String> queryTerms, InvertedIndex index, FieldWeights weights, int topK) {
        if (queryTerms == null || queryTerms.isEmpty() || index.getTotalDocuments() == 0) {
            return Collections.emptyList();
        }

        int totalDocs = index.getTotalDocuments();
        // Candidate document ID -> Map<Term, TermScore>
        Map<Long, Map<String, Double>> candidateScores = new HashMap<>();

        for (String term : queryTerms) {
            PostingList postings = index.getPostings(term);
            if (postings == null || postings.getDocFrequency() == 0) {
                continue;
            }

            int df = postings.getDocFrequency();
            // Smoothed IDF: ln(1 + N / DF)
            double idf = Math.log(1.0 + (double) totalDocs / df);

            for (Posting p : postings.getAllPostings()) {
                long docId = p.getDocId();

                // Weighted raw term frequency across fields
                double weightedCount =
                        weights.getTitleWeight() * p.getTitleFrequency() +
                        weights.getHeadingWeight() * p.getHeadingFrequency() +
                        weights.getDescriptionWeight() * p.getDescriptionFrequency() +
                        weights.getBodyWeight() * p.getBodyFrequency();

                if (weightedCount <= 0) {
                    continue;
                }

                // Sub-linear TF logarithmic scaling
                double tf = 1.0 + Math.log(weightedCount);
                double termScore = tf * idf;

                candidateScores.computeIfAbsent(docId, k -> new HashMap<>()).put(term, termScore);
            }
        }

        if (candidateScores.isEmpty()) {
            return Collections.emptyList();
        }

        // Min-Heap of size topK: root has lowest score among top-K
        PriorityQueue<ScoredDocument> minHeap = new PriorityQueue<>(Comparator.comparingDouble(ScoredDocument::getScore));

        for (Map.Entry<Long, Map<String, Double>> entry : candidateScores.entrySet()) {
            long docId = entry.getKey();
            Map<String, Double> termBreakdown = entry.getValue();

            double totalScore = 0.0;
            for (double s : termBreakdown.values()) {
                totalScore += s;
            }

            ScoredDocument scoredDoc = new ScoredDocument(docId, totalScore, termBreakdown);

            if (minHeap.size() < topK) {
                minHeap.offer(scoredDoc);
            } else if (totalScore > minHeap.peek().getScore()) {
                minHeap.poll();
                minHeap.offer(scoredDoc);
            }
        }

        // Extract from Min-Heap and sort in descending order
        List<ScoredDocument> results = new ArrayList<>(minHeap);
        results.sort(Comparator.naturalOrder()); // natural ordering is descending
        return results;
    }
}
