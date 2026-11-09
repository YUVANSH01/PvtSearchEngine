package com.privasearch.api;

import com.privasearch.dto.SearchResponseDto;
import com.privasearch.indexing.InvertedIndex;
import com.privasearch.preprocessing.TextPipeline;
import com.privasearch.search.SearchService;
import com.privasearch.security.SafeWebCrawler;
import com.privasearch.security.UrlSecurityValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class DocumentIngestionControllerTest {

    private InvertedIndex invertedIndex;
    private TextPipeline textPipeline;
    private SearchService searchService;
    private DocumentIngestionController ingestionController;

    @BeforeEach
    public void setUp() {
        invertedIndex = new InvertedIndex();
        textPipeline = new TextPipeline();
        searchService = new SearchService(invertedIndex, textPipeline);
        SafeWebCrawler crawler = new SafeWebCrawler(new UrlSecurityValidator());
        ingestionController = new DocumentIngestionController(invertedIndex, textPipeline, searchService, crawler);
    }

    @Test
    public void testIngestNewDocumentAndImmediateSearchAvailability() {
        // Query before ingestion should yield 0 results
        SearchResponseDto beforeResponse = searchService.search("cybersecurity", "tfidf", 1, 10);
        assertEquals(0, beforeResponse.getTotalResults(), "Query should have 0 results prior to ingestion");

        // Ingest new document through controller API
        Map<String, String> payload = Map.of(
                "title", "Zero Trust Cybersecurity Architecture",
                "url", "https://security.example.org/zero-trust",
                "description", "Comprehensive guide to microsegmentation and identity authentication",
                "headings", "Principles of Zero Trust; Identity Verification; Least Privilege",
                "content", "Zero trust cybersecurity eliminates implicit trust and continuously validates every digital interaction."
        );

        ResponseEntity<Map<String, Object>> response = ingestionController.ingestText(payload);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Document indexed successfully.", response.getBody().get("message"));

        long docId = ((Number) response.getBody().get("id")).longValue();
        assertTrue(docId >= 1000);

        // Immediate search test without restarting server
        SearchResponseDto afterResponse = searchService.search("cybersecurity", "tfidf", 1, 10);
        assertEquals(1, afterResponse.getTotalResults(), "Document should be searchable immediately after ingestion");
        assertEquals(docId, afterResponse.getResults().get(0).getId());
        assertEquals("Zero Trust Cybersecurity Architecture", afterResponse.getResults().get(0).getTitle());
        assertTrue(afterResponse.getResults().get(0).getSnippet().toLowerCase().contains("cybersecurity"));

        // Search with Okapi BM25 ranker mode immediately
        SearchResponseDto bm25Response = searchService.search("cybersecurity microsegmentation", "bm25", 1, 10);
        assertEquals(1, bm25Response.getTotalResults());
        assertEquals(docId, bm25Response.getResults().get(0).getId());
    }

    @Test
    public void testEmptyContentValidationReturns400() {
        // Empty content
        Map<String, String> emptyContentPayload = Map.of(
                "title", "Valid Title",
                "content", "   "
        );
        ResponseEntity<Map<String, Object>> res1 = ingestionController.ingestText(emptyContentPayload);
        assertEquals(HttpStatus.BAD_REQUEST, res1.getStatusCode());
        assertEquals(400, res1.getBody().get("status"));
        assertTrue(res1.getBody().get("error").toString().contains("content"));

        // Empty title
        Map<String, String> emptyTitlePayload = Map.of(
                "title", "   ",
                "content", "Valid content here"
        );
        ResponseEntity<Map<String, Object>> res2 = ingestionController.ingestText(emptyTitlePayload);
        assertEquals(HttpStatus.BAD_REQUEST, res2.getStatusCode());
        assertEquals(400, res2.getBody().get("status"));
        assertTrue(res2.getBody().get("error").toString().contains("title"));

        // Null/empty body
        ResponseEntity<Map<String, Object>> res3 = ingestionController.ingestText(null);
        assertEquals(HttpStatus.BAD_REQUEST, res3.getStatusCode());
        assertEquals(400, res3.getBody().get("status"));
    }

    @Test
    public void testDuplicateUrlAndTitleReturns409Conflict() {
        Map<String, String> payload = Map.of(
                "title", "Distributed Consensus Protocols",
                "url", "https://raft.example.com/spec",
                "content", "Consensus algorithms ensure fault tolerant state machines."
        );

        // First ingestion succeeds
        ResponseEntity<Map<String, Object>> res1 = ingestionController.ingestText(payload);
        assertEquals(HttpStatus.OK, res1.getStatusCode());

        // Duplicate URL attempt returns 409 Conflict
        Map<String, String> dupUrlPayload = Map.of(
                "title", "Different Title",
                "url", "https://raft.example.com/spec",
                "content", "Different content."
        );
        ResponseEntity<Map<String, Object>> dupUrlRes = ingestionController.ingestText(dupUrlPayload);
        assertEquals(HttpStatus.CONFLICT, dupUrlRes.getStatusCode());
        assertEquals(409, dupUrlRes.getBody().get("status"));
        assertTrue(dupUrlRes.getBody().get("error").toString().contains("already exists"));

        // Duplicate Title attempt returns 409 Conflict
        Map<String, String> dupTitlePayload = Map.of(
                "title", "Distributed Consensus Protocols",
                "url", "https://other.example.com/article",
                "content", "Other content."
        );
        ResponseEntity<Map<String, Object>> dupTitleRes = ingestionController.ingestText(dupTitlePayload);
        assertEquals(HttpStatus.CONFLICT, dupTitleRes.getStatusCode());
        assertEquals(409, dupTitleRes.getBody().get("status"));
        assertTrue(dupTitleRes.getBody().get("error").toString().contains("already exists"));
    }

    @Test
    public void testOversizedDocumentReturns400() {
        String oversizedContent = "A".repeat(DocumentIngestionController.MAX_CONTENT_CHARS + 10);
        Map<String, String> payload = Map.of(
                "title", "Huge Document",
                "content", oversizedContent
        );

        ResponseEntity<Map<String, Object>> res = ingestionController.ingestText(payload);
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals(400, res.getBody().get("status"));
        assertTrue(res.getBody().get("error").toString().contains("oversized"));
    }
}
