package com.privasearch.api;

import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.search.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * REST API for inspecting and managing indexed document metadata.
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final InvertedIndex invertedIndex;
    private final SearchService searchService;

    public DocumentController(InvertedIndex invertedIndex, SearchService searchService) {
        this.invertedIndex = invertedIndex;
        this.searchService = searchService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<IndexedDocument> getDocumentById(@PathVariable("id") long id) {
        IndexedDocument doc = invertedIndex.getDocument(id);
        if (doc == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(doc);
    }

    @GetMapping
    public ResponseEntity<List<IndexedDocument>> getAllDocuments() {
        return ResponseEntity.ok(new ArrayList<>(invertedIndex.getAllDocuments().values()));
    }

    /**
     * Deletes a document from the inverted index by its ID.
     * Removes its postings from all terms and refreshes the spell checker.
     *
     * @param id document ID to remove
     * @return 200 with removal confirmation or 404 if not found
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteDocument(@PathVariable("id") long id) {
        IndexedDocument doc = invertedIndex.getDocument(id);
        if (doc == null) {
            return ResponseEntity.notFound().build();
        }

        String title = doc.getTitle();
        boolean removed = invertedIndex.removeDocument(id);
        if (!removed) {
            return ResponseEntity.notFound().build();
        }

        searchService.refreshSpellChecker();

        return ResponseEntity.ok(Map.of(
                "message", "Document removed from index.",
                "id", id,
                "title", title,
                "stats", invertedIndex.getStats()
        ));
    }
}
