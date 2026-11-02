package com.privasearch.dto;

import java.util.List;
import java.util.Map;

/**
 * Clean search result object returned to client without exposing database internals.
 */
public class SearchResultDto {
    private final long id;
    private final String title;
    private final String url;
    private final String domain;
    private final String snippet;
    private final double score;
    private final List<String> matchedTerms;
    private final Map<String, Double> termScores;

    public SearchResultDto(long id, String title, String url, String domain,
                           String snippet, double score, List<String> matchedTerms,
                           Map<String, Double> termScores) {
        this.id = id;
        this.title = title;
        this.url = url;
        this.domain = domain;
        this.snippet = snippet;
        this.score = score;
        this.matchedTerms = matchedTerms;
        this.termScores = termScores;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }

    public String getDomain() {
        return domain;
    }

    public String getSnippet() {
        return snippet;
    }

    public double getScore() {
        return score;
    }

    public List<String> getMatchedTerms() {
        return matchedTerms;
    }

    public Map<String, Double> getTermScores() {
        return termScores;
    }
}
