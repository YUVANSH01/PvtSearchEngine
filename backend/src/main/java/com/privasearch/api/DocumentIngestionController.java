package com.privasearch.api;

import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import com.privasearch.search.SearchService;
import com.privasearch.security.SafeWebCrawler;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * REST API for ingesting new documents into the inverted index at runtime.
 * Supports two modes:
 *   POST /api/ingest/text — user-provided structured content (title, URL, description, content)
 *   POST /api/ingest/url  — crawl a web URL using hardened crawler with SSRF protection
 */
@RestController
@RequestMapping("/api/ingest")
public class DocumentIngestionController {

    private static final Logger logger = LoggerFactory.getLogger(DocumentIngestionController.class);
    public static final int MAX_CONTENT_CHARS = 100_000; // Max allowed content length (100k chars)
    public static final int MAX_TITLE_CHARS = 300;
    public static final int MAX_URL_CHARS = 2048;

    /** Atomic ID counter starting from 1000 to avoid collision with sample data IDs */
    private final AtomicLong idCounter = new AtomicLong(1000);

    private final InvertedIndex invertedIndex;
    private final TextPipeline textPipeline;
    private final SearchService searchService;
    private final SafeWebCrawler safeWebCrawler;

    public DocumentIngestionController(InvertedIndex invertedIndex, TextPipeline textPipeline,
                                       SearchService searchService, SafeWebCrawler safeWebCrawler) {
        this.invertedIndex = invertedIndex;
        this.textPipeline = textPipeline;
        this.searchService = searchService;
        this.safeWebCrawler = safeWebCrawler;
    }

    /**
     * Ingests a manually provided document.
     * Body: { title, url, description, headings, content, domain }
     */
    @PostMapping("/text")
    public ResponseEntity<Map<String, Object>> ingestText(@RequestBody(required = false) Map<String, String> body) {
        if (body == null || body.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", "Request body is missing or empty."
            ));
        }

        String title   = body.getOrDefault("title", "").trim();
        String url     = body.getOrDefault("url", "").trim();
        String desc    = body.getOrDefault("description", "").trim();
        String heads   = body.getOrDefault("headings", "").trim();
        String content = body.getOrDefault("content", "").trim();
        String domain  = body.getOrDefault("domain", "").trim();

        // 1. Empty / Blank Validation (400 Bad Request)
        if (title.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", "Field 'title' is required and cannot be blank."
            ));
        }
        if (content.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", "Field 'content' is required and cannot be blank."
            ));
        }

        // 2. Oversized Document Validation (400 Bad Request)
        if (content.length() > MAX_CONTENT_CHARS) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", String.format("Document content is oversized (%d chars). Maximum allowed is %d chars.",
                            content.length(), MAX_CONTENT_CHARS)
            ));
        }
        if (title.length() > MAX_TITLE_CHARS) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", String.format("Document title is too long (%d chars). Maximum allowed is %d chars.",
                            title.length(), MAX_TITLE_CHARS)
            ));
        }
        if (url.length() > MAX_URL_CHARS) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", String.format("Document URL is too long (%d chars). Maximum allowed is %d chars.",
                            url.length(), MAX_URL_CHARS)
            ));
        }

        // 3. Duplicate URL / Title Validation (409 Conflict)
        if (!url.isEmpty() && invertedIndex.hasDocumentWithUrl(url)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "status", 409,
                    "error", String.format("A document with URL '%s' already exists in the index.", url)
            ));
        }
        if (invertedIndex.hasDocumentWithTitle(title)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "status", 409,
                    "error", String.format("A document with title '%s' already exists in the index.", title)
            ));
        }

        // 4. Domain inference & normalization
        if (domain.isEmpty() && !url.isEmpty()) {
            domain = extractDomain(url);
        }
        if (domain.isEmpty()) {
            domain = "user-provided";
        }

        long id = idCounter.getAndIncrement();
        IndexedDocument doc = new IndexedDocument(id, url, title, desc, heads, content, domain);
        invertedIndex.indexDocument(doc, textPipeline);
        searchService.refreshSpellChecker();

        logger.info("Ingested manual document #{}: '{}' ({} content chars)", id, title, content.length());
        return ResponseEntity.ok(Map.of(
                "message", "Document indexed successfully.",
                "id", id,
                "title", title,
                "domain", domain,
                "docLength", doc.getDocLength(),
                "stats", invertedIndex.getStats()
        ));
    }

    /**
     * Crawls a URL with Jsoup and automatically extracts title, headings, description, and body text.
     * Body: { url }
     */
    @PostMapping("/url")
    public ResponseEntity<Map<String, Object>> ingestUrl(@RequestBody(required = false) Map<String, String> body) {
        if (body == null || body.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", "Request body is missing or empty."
            ));
        }

        String url = body.getOrDefault("url", "").trim();

        if (url.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", "Field 'url' is required and cannot be blank."
            ));
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", "URL must begin with http:// or https://"
            ));
        }
        if (url.length() > MAX_URL_CHARS) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", 400,
                    "error", String.format("URL exceeds maximum length of %d chars.", MAX_URL_CHARS)
            ));
        }

        // Duplicate URL check before initiating network crawl (409 Conflict)
        if (invertedIndex.hasDocumentWithUrl(url)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "status", 409,
                    "error", String.format("A document with URL '%s' is already indexed.", url)
            ));
        }

        try {
            Document jsoupDoc = safeWebCrawler.crawl(url);

            String title = jsoupDoc.title().trim();
            if (title.isEmpty()) title = "Untitled Page";

            // Duplicate title check
            if (invertedIndex.hasDocumentWithTitle(title)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                        "status", 409,
                        "error", String.format("A document with title '%s' already exists in the index.", title)
                ));
            }

            // Extract headings (h1-h3) as semicolon-joined string
            Elements headingEls = jsoupDoc.select("h1, h2, h3");
            String headings = headingEls.eachText().stream()
                    .filter(h -> !h.isBlank())
                    .collect(Collectors.joining("; "));

            // Description from meta description tag
            String description = jsoupDoc.select("meta[name=description]").attr("content").trim();
            if (description.isEmpty()) {
                description = jsoupDoc.select("p").first() != null
                        ? jsoupDoc.select("p").first().text()
                        : "";
            }

            // Body text: all visible text stripped of scripts/styles
            jsoupDoc.select("script, style, nav, footer, header, aside, noscript").remove();
            String content = jsoupDoc.body() != null
                    ? jsoupDoc.body().text()
                    : jsoupDoc.text();

            if (content.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "status", 400,
                        "error", "Extracted web page content was empty."
                ));
            }

            if (content.length() > MAX_CONTENT_CHARS) {
                return ResponseEntity.badRequest().body(Map.of(
                        "status", 400,
                        "error", String.format("Crawled page content is oversized (%d chars). Maximum allowed is %d chars.",
                                content.length(), MAX_CONTENT_CHARS)
                ));
            }

            String domain = extractDomain(url);
            long id = idCounter.getAndIncrement();

            IndexedDocument doc = new IndexedDocument(id, url, title, description, headings, content, domain);
            invertedIndex.indexDocument(doc, textPipeline);
            searchService.refreshSpellChecker();

            logger.info("Crawled and indexed URL '{}' as doc #{}: '{}' ({} content chars)",
                    url, id, title, content.length());

            return ResponseEntity.ok(Map.of(
                    "message", "URL crawled and indexed successfully.",
                    "id", id,
                    "title", title,
                    "domain", domain,
                    "headings", headings,
                    "description", description,
                    "contentLength", content.length(),
                    "docLength", doc.getDocLength(),
                    "stats", invertedIndex.getStats()
            ));

        } catch (SecurityException e) {
            logger.warn("Security policy blocked crawl for URL '{}': {}", url, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                    "status", 400,
                    "error", "Security restriction: " + e.getMessage()
            ));
        } catch (IOException e) {
            logger.warn("Failed to crawl URL '{}': {}", url, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                    "status", 502,
                    "error", "Could not crawl URL: " + e.getMessage()
            ));
        } catch (Exception e) {
            logger.error("Unexpected error during URL crawl for '{}': {}", url, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                    "status", 400,
                    "error", "Failed to process URL: " + e.getMessage()
            ));
        }
    }

    private String extractDomain(String url) {
        try {
            return URI.create(url).getHost();
        } catch (Exception e) {
            return "unknown";
        }
    }
}

