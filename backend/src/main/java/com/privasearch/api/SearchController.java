package com.privasearch.api;

import com.privasearch.dto.SearchResponseDto;
import com.privasearch.search.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for executing private search queries against the custom inverted index.
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /**
     * Executes a search query.
     *
     * @param q     raw search query string (e.g. "java hashmap")
     * @param mode  ranking algorithm mode ("tfidf" or "bm25", default: "tfidf" in Phase 1)
     * @param page  1-indexed page number (default: 1)
     * @param size  number of results per page (default: 10)
     * @return search response containing scored results and internal transparency metrics
     */
    @GetMapping
    public ResponseEntity<SearchResponseDto> search(
            @RequestParam(name = "q", defaultValue = "") String q,
            @RequestParam(name = "mode", defaultValue = "tfidf") String mode,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {

        SearchResponseDto response = searchService.search(q, mode, page, size);
        return ResponseEntity.ok(response);
    }
}
