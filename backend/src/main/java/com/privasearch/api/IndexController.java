package com.privasearch.api;

import com.privasearch.data.SampleDataLoader;
import com.privasearch.indexing.IndexStats;
import com.privasearch.indexing.InvertedIndex;
import com.privasearch.search.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API for inspecting inverted index statistics and managing the index lifecycle.
 */
@RestController
@RequestMapping("/api/index")
public class IndexController {

    private final InvertedIndex invertedIndex;
    private final SampleDataLoader sampleDataLoader;
    private final SearchService searchService;

    public IndexController(InvertedIndex invertedIndex, SampleDataLoader sampleDataLoader,
                           SearchService searchService) {
        this.invertedIndex = invertedIndex;
        this.sampleDataLoader = sampleDataLoader;
        this.searchService = searchService;
    }

    @GetMapping("/stats")
    public ResponseEntity<IndexStats> getStats() {
        return ResponseEntity.ok(invertedIndex.getStats());
    }

    @PostMapping("/sample-data")
    public ResponseEntity<Map<String, Object>> reloadSampleData() {
        int count = sampleDataLoader.loadSampleData();
        searchService.refreshSpellChecker();
        return ResponseEntity.ok(Map.of(
                "message", "Sample data loaded successfully",
                "indexedDocuments", count,
                "stats", invertedIndex.getStats()
        ));
    }

    /**
     * Wipes the entire in-memory index, clearing all documents, postings,
     * and vocabulary. Irreversible without re-ingestion.
     *
     * @return confirmation with zeroed stats
     */
    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, Object>> clearIndex() {
        int previousCount = invertedIndex.getTotalDocuments();
        invertedIndex.clear();
        searchService.refreshSpellChecker();
        return ResponseEntity.ok(Map.of(
                "message", "Index cleared successfully.",
                "removedDocuments", previousCount,
                "stats", invertedIndex.getStats()
        ));
    }
}
