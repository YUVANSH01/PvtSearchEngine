package com.privasearch.data;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.TextPipeline;
import com.privasearch.search.SearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Loads sample technical computer science documents on application startup,
 * indexing them into the inverted index to allow instant testing.
 */
@Component
public class SampleDataLoader implements CommandLineRunner {
    private static final Logger logger = LoggerFactory.getLogger(SampleDataLoader.class);

    private final InvertedIndex invertedIndex;
    private final TextPipeline textPipeline;
    private final ObjectMapper objectMapper;
    private final SearchService searchService;

    public SampleDataLoader(InvertedIndex invertedIndex, TextPipeline textPipeline,
                            ObjectMapper objectMapper, @Lazy SearchService searchService) {
        this.invertedIndex = invertedIndex;
        this.textPipeline = textPipeline;
        this.objectMapper = objectMapper;
        this.searchService = searchService;
    }

    @Override
    public void run(String... args) {
        loadSampleData();
    }

    public synchronized int loadSampleData() {
        String resourcePath = "/data/sample-documents.json";
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                logger.warn("Sample documents resource not found at {}", resourcePath);
                return 0;
            }

            List<Map<String, Object>> rawDocs = objectMapper.readValue(is, new TypeReference<>() {});
            int count = 0;
            for (Map<String, Object> map : rawDocs) {
                long id = ((Number) map.get("id")).longValue();
                String url = (String) map.get("url");
                String title = (String) map.get("title");
                String description = (String) map.get("description");
                String headings = (String) map.get("headings");
                String content = (String) map.get("content");
                String domain = (String) map.get("domain");

                IndexedDocument doc = new IndexedDocument(id, url, title, description, headings, content, domain);
                invertedIndex.indexDocument(doc, textPipeline);
                count++;
            }

            // Refresh spell checker after bulk index load
            searchService.refreshSpellChecker();

            logger.info("Successfully ingested and indexed {} sample documents. Vocabulary size: {}. Stats: {}",
                    count, invertedIndex.getVocabularySize(), invertedIndex.getStats());
            return count;
        } catch (Exception e) {
            logger.error("Failed to load sample documents from {}: {}", resourcePath, e.getMessage(), e);
            return 0;
        }
    }
}

