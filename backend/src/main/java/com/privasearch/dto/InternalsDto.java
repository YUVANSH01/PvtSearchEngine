package com.privasearch.dto;

import java.util.List;
import java.util.Map;

/**
 * Developer and portfolio transparency DTO exposing real search engine internals
 * (parsed terms, inverted index candidate counts, and mathematical term score contributions).
 */
public class InternalsDto {
    private final String rawQuery;
    private final List<String> parsedTerms;
    private final String retrievalMethod;
    private final String rankingAlgorithm;
    private final int candidateDocumentsCount;
    private final Long topResultDocId;
    private final Double topResultScore;
    private final Map<String, Double> topResultTermScores;
    private final long executionTimeMs;

    public InternalsDto(String rawQuery, List<String> parsedTerms, String retrievalMethod,
                        String rankingAlgorithm, int candidateDocumentsCount, Long topResultDocId,
                        Double topResultScore, Map<String, Double> topResultTermScores, long executionTimeMs) {
        this.rawQuery = rawQuery;
        this.parsedTerms = parsedTerms;
        this.retrievalMethod = retrievalMethod;
        this.rankingAlgorithm = rankingAlgorithm;
        this.candidateDocumentsCount = candidateDocumentsCount;
        this.topResultDocId = topResultDocId;
        this.topResultScore = topResultScore;
        this.topResultTermScores = topResultTermScores;
        this.executionTimeMs = executionTimeMs;
    }

    public String getRawQuery() {
        return rawQuery;
    }

    public List<String> getParsedTerms() {
        return parsedTerms;
    }

    public String getRetrievalMethod() {
        return retrievalMethod;
    }

    public String getRankingAlgorithm() {
        return rankingAlgorithm;
    }

    public int getCandidateDocumentsCount() {
        return candidateDocumentsCount;
    }

    public Long getTopResultDocId() {
        return topResultDocId;
    }

    public Double getTopResultScore() {
        return topResultScore;
    }

    public Map<String, Double> getTopResultTermScores() {
        return topResultTermScores;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }
}
