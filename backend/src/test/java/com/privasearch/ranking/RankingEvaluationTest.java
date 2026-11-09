package com.privasearch.ranking;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.privasearch.dto.SearchResponseDto;
import com.privasearch.dto.SearchResultDto;
import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import com.privasearch.search.SearchService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.InputStream;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Offline Information Retrieval (IR) Evaluation Harness.
 *
 * Compares Okapi BM25 and TF-IDF using a ground-truth judged corpus.
 * Measures:
 *   - Precision@10
 *   - Recall@10
 *   - Mean Reciprocal Rank (MRR)
 *   - Normalized Discounted Cumulative Gain (NDCG@10)
 *   - Query Latency (Median p50 and 95th percentile p95)
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class RankingEvaluationTest {

    private SearchService searchService;
    private InvertedIndex invertedIndex;
    private TextPipeline textPipeline;

    private static class EvalQuery {
        final String query;
        final Set<Long> relevantDocIds;

        EvalQuery(String query, Set<Long> relevantDocIds) {
            this.query = query;
            this.relevantDocIds = relevantDocIds;
        }
    }

    private List<EvalQuery> benchmarkQueries;

    @BeforeAll
    public void setupCorpusAndQueries() throws Exception {
        invertedIndex = new InvertedIndex();
        textPipeline = new TextPipeline();
        searchService = new SearchService(invertedIndex, textPipeline);

        // 1. Ingest actual sample technical documents
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream is = getClass().getResourceAsStream("/data/sample-documents.json")) {
            assertNotNull(is, "Sample documents must be present on test classpath");
            List<Map<String, Object>> rawDocs = mapper.readValue(is, new TypeReference<>() {});
            for (Map<String, Object> map : rawDocs) {
                long id = ((Number) map.get("id")).longValue();
                String url = (String) map.get("url");
                String title = (String) map.get("title");
                String desc = (String) map.get("description");
                String headings = (String) map.get("headings");
                String content = (String) map.get("content");
                String domain = (String) map.get("domain");

                IndexedDocument doc = new IndexedDocument(id, url, title, desc, headings, content, domain);
                invertedIndex.indexDocument(doc, textPipeline);
            }
        }
        searchService.refreshSpellChecker();

        // 2. Define standard benchmark queries with ground-truth relevant document IDs
        benchmarkQueries = List.of(
                // Q1: Java HashMap internals -> Doc 1 (Java HashMap), Doc 2 (ConcurrentHashMap)
                new EvalQuery("java hashmap architecture", Set.of(1L, 2L)),

                // Q2: Inverted index and search engine retrieval -> Doc 3 (Inverted Index), Doc 4 (IR Ranking)
                new EvalQuery("inverted index search retrieval", Set.of(3L, 4L)),

                // Q3: Balanced binary trees and Red-Black tree -> Doc 5 (AVL vs Red-Black Trees), Doc 1 (HashMap treeification)
                new EvalQuery("balanced binary search trees red black", Set.of(5L, 1L)),

                // Q4: Relational database B-Tree index -> Doc 6 (B-Trees and B+ Trees in Relational Database Indexing)
                new EvalQuery("database b trees relational indexing", Set.of(6L)),

                // Q5: Okapi BM25 and TF-IDF relevance scoring -> Doc 4 (Information Retrieval Ranking: TF-IDF vs BM25)
                new EvalQuery("information retrieval ranking tfidf bm25", Set.of(4L))
        );
    }

    public static class MetricResult {
        public double precisionAt10;
        public double recallAt10;
        public double mrr;
        public double ndcgAt10;
        public double p50LatencyUs;
        public double p95LatencyUs;
    }

    private MetricResult evaluate(String mode) {
        int k = 10;
        double sumPrecision = 0.0;
        double sumRecall = 0.0;
        double sumReciprocalRank = 0.0;
        double sumNdcg = 0.0;

        List<Double> latenciesUs = new ArrayList<>();

        for (EvalQuery eq : benchmarkQueries) {
            SearchResponseDto resp = searchService.search(eq.query, mode, 1, k);
            List<SearchResultDto> results = resp.getResults();

            // Precision@10 & Recall@10
            int relevantRetrieved = 0;
            Double firstRank = null;

            for (int rank = 0; rank < results.size(); rank++) {
                long docId = results.get(rank).getId();
                if (eq.relevantDocIds.contains(docId)) {
                    relevantRetrieved++;
                    if (firstRank == null) {
                        firstRank = (double) (rank + 1);
                    }
                }
            }

            double pAtK = (double) relevantRetrieved / k;
            double rAtK = eq.relevantDocIds.isEmpty() ? 0.0 : (double) relevantRetrieved / eq.relevantDocIds.size();
            double rr = (firstRank != null) ? 1.0 / firstRank : 0.0;

            // NDCG@10
            double dcg = 0.0;
            for (int i = 0; i < results.size(); i++) {
                long docId = results.get(i).getId();
                int rel = eq.relevantDocIds.contains(docId) ? 1 : 0;
                dcg += (Math.pow(2, rel) - 1.0) / (Math.log(i + 2) / Math.log(2.0));
            }

            double idcg = 0.0;
            int idealCount = Math.min(k, eq.relevantDocIds.size());
            for (int i = 0; i < idealCount; i++) {
                idcg += (Math.pow(2, 1) - 1.0) / (Math.log(i + 2) / Math.log(2.0));
            }
            double ndcg = idcg > 0 ? dcg / idcg : 0.0;

            sumPrecision += pAtK;
            sumRecall += rAtK;
            sumReciprocalRank += rr;
            sumNdcg += ndcg;

            // Micro-benchmark 50 timed iterations per query for latency percentiles
            for (int iter = 0; iter < 50; iter++) {
                long t0 = System.nanoTime();
                searchService.search(eq.query, mode, 1, k);
                long t1 = System.nanoTime();
                latenciesUs.add((t1 - t0) / 1000.0);
            }
        }

        int qCount = benchmarkQueries.size();
        MetricResult res = new MetricResult();
        res.precisionAt10 = sumPrecision / qCount;
        res.recallAt10 = sumRecall / qCount;
        res.mrr = sumReciprocalRank / qCount;
        res.ndcgAt10 = sumNdcg / qCount;

        Collections.sort(latenciesUs);
        res.p50LatencyUs = latenciesUs.get(latenciesUs.size() / 2);
        res.p95LatencyUs = latenciesUs.get((int) (latenciesUs.size() * 0.95));

        return res;
    }

    @Test
    public void testCompareBM25AndTfIdf() {
        MetricResult bm25 = evaluate("bm25");
        MetricResult tfidf = evaluate("tfidf");

        System.out.println("==========================================================================");
        System.out.println("                 OFFLINE IR BENCHMARK EVALUATION RESULTS                  ");
        System.out.println("==========================================================================");
        System.out.printf("%-18s | %-12s | %-12s\n", "Metric", "Okapi BM25", "TF-IDF");
        System.out.println("-------------------+--------------+--------------");
        System.out.printf("%-18s | %-12.4f | %-12.4f\n", "Precision@10", bm25.precisionAt10, tfidf.precisionAt10);
        System.out.printf("%-18s | %-12.4f | %-12.4f\n", "Recall@10", bm25.recallAt10, tfidf.recallAt10);
        System.out.printf("%-18s | %-12.4f | %-12.4f\n", "MRR", bm25.mrr, tfidf.mrr);
        System.out.printf("%-18s | %-12.4f | %-12.4f\n", "NDCG@10", bm25.ndcgAt10, tfidf.ndcgAt10);
        System.out.printf("%-18s | %-10.2f µs | %-10.2f µs\n", "Median Latency (p50)", bm25.p50LatencyUs, tfidf.p50LatencyUs);
        System.out.printf("%-18s | %-10.2f µs | %-10.2f µs\n", "p95 Latency", bm25.p95LatencyUs, tfidf.p95LatencyUs);
        System.out.println("==========================================================================");

        // Sanity assertions
        assertTrue(bm25.mrr > 0.8, "BM25 MRR should exceed 0.8 on relevant technical queries");
        assertTrue(tfidf.mrr > 0.8, "TF-IDF MRR should exceed 0.8 on relevant technical queries");
        assertTrue(bm25.ndcgAt10 > 0.8, "BM25 NDCG@10 should exceed 0.8");
        assertTrue(bm25.p95LatencyUs < 50_000, "In-memory p95 query latency should be well under 50ms (in microseconds)");
    }
}

