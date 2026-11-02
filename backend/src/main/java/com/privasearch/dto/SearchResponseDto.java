package com.privasearch.dto;

import java.util.List;

/**
 * Standard API response envelope for search queries.
 */
public class SearchResponseDto {
    private final String query;
    private final int totalResults;
    private final int page;
    private final int size;
    private final long executionTimeMs;
    private final String searchMode;
    private final List<SearchResultDto> results;
    private final InternalsDto internals;
    private final String didYouMean;

    public SearchResponseDto(String query, int totalResults, int page, int size,
                             long executionTimeMs, String searchMode,
                             List<SearchResultDto> results, InternalsDto internals,
                             String didYouMean) {
        this.query = query;
        this.totalResults = totalResults;
        this.page = page;
        this.size = size;
        this.executionTimeMs = executionTimeMs;
        this.searchMode = searchMode;
        this.results = results;
        this.internals = internals;
        this.didYouMean = didYouMean;
    }

    public String getQuery() {
        return query;
    }

    public int getTotalResults() {
        return totalResults;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public String getSearchMode() {
        return searchMode;
    }

    public List<SearchResultDto> getResults() {
        return results;
    }

    public InternalsDto getInternals() {
        return internals;
    }

    public String getDidYouMean() {
        return didYouMean;
    }
}
