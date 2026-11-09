package com.privasearch.search;

import com.privasearch.dto.InternalsDto;
import com.privasearch.dto.SearchResponseDto;
import com.privasearch.dto.SearchResultDto;
import com.privasearch.indexing.InvertedIndex;
import com.privasearch.model.IndexedDocument;
import com.privasearch.preprocessing.SpellChecker;
import com.privasearch.preprocessing.TextPipeline;
import com.privasearch.preprocessing.Token;
import com.privasearch.ranking.BM25Ranker;
import com.privasearch.ranking.FieldWeights;
import com.privasearch.ranking.RankingStrategy;
import com.privasearch.ranking.ScoredDocument;
import com.privasearch.ranking.TfIdfRanker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Core Search Service orchestrating query processing, inverted index candidate retrieval,
 * relevance ranking, snippet generation, and performance latency measurement.
 */
@Service
public class SearchService {
    private static final Logger logger = LoggerFactory.getLogger(SearchService.class);

    private final InvertedIndex invertedIndex;
    private final TextPipeline textPipeline;
    private final SnippetGenerator snippetGenerator;
    private final FieldWeights fieldWeights;
    private final Map<String, RankingStrategy> rankingStrategies;
    private final SpellChecker spellChecker;

    public SearchService(InvertedIndex invertedIndex, TextPipeline textPipeline) {
        this.invertedIndex = invertedIndex;
        this.textPipeline = textPipeline;
        this.snippetGenerator = new SnippetGenerator();
        this.fieldWeights = new FieldWeights();
        this.rankingStrategies = new HashMap<>();
        this.spellChecker = new SpellChecker();

        // Register TF-IDF ranker (baseline)
        TfIdfRanker tfIdfRanker = new TfIdfRanker();
        rankingStrategies.put(tfIdfRanker.getName(), tfIdfRanker);

        // Register Okapi BM25 ranker (Phase 2)
        BM25Ranker bm25Ranker = new BM25Ranker();
        rankingStrategies.put(bm25Ranker.getName(), bm25Ranker);
    }

    /**
     * Registers an additional ranking strategy at runtime.
     */
    public void registerRankingStrategy(RankingStrategy strategy) {
        if (strategy != null) {
            rankingStrategies.put(strategy.getName().toLowerCase(), strategy);
        }
    }

    /**
     * Refreshes the spell checker vocabulary from the current index.
     * Prefers unstemmed vocabulary if available for human-readable suggestions.
     * Call after bulk indexing or document ingestion.
     */
    public void refreshSpellChecker() {
        Set<String> rawVocab = invertedIndex.getRawVocabulary();
        if (rawVocab != null && !rawVocab.isEmpty()) {
            spellChecker.initialize(rawVocab);
        } else {
            spellChecker.initialize(invertedIndex.getVocabulary());
        }
    }

    /**
     * Executes a search query through the inverted index and ranking pipeline.
     * Sanitizes input and cleanly handles:
     * - Empty or whitespace-only queries
     * - Single-character queries
     * - Stop-word only queries
     * - Queries containing only punctuation or special characters
     */
    public SearchResponseDto search(String rawQuery, String mode, int page, int size) {
        long startTime = System.currentTimeMillis();

        String searchMode = (mode != null && rankingStrategies.containsKey(mode.toLowerCase(Locale.ROOT)))
                ? mode.toLowerCase(Locale.ROOT)
                : "tfidf";

        RankingStrategy ranker = rankingStrategies.getOrDefault(searchMode, rankingStrategies.get("tfidf"));

        // 1. Sanitize and validate query
        String sanitizedQuery = sanitizeQuery(rawQuery);

        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(size, 100));

        // Case A: Query is null, blank, or trimmed to empty
        if (sanitizedQuery.isEmpty()) {
            return emptyResponse(rawQuery, sanitizedQuery, searchMode, safePage, safeSize, startTime,
                    "Empty or blank query entered.", ranker.getName());
        }

        // Case B: Single character query (e.g. "?", "a", "1", "x")
        // In search engines, single character queries either contain no semantic index terms
        // or lead to unselective lookups. Provide a clean zero-result response.
        if (sanitizedQuery.length() == 1) {
            return emptyResponse(rawQuery, sanitizedQuery, searchMode, safePage, safeSize, startTime,
                    "Single-character query does not match any indexed key terms.", ranker.getName());
        }

        // 2. Extract tokens from raw query using Tokenizer
        List<Token> rawTokens = textPipeline.getTokenizer().tokenize(sanitizedQuery);

        // Case C: Query had only punctuation or special characters (e.g., "!@#$%^&*()_+{}[]:;<>,.?/~\`")
        if (rawTokens.isEmpty()) {
            return emptyResponse(rawQuery, sanitizedQuery, searchMode, safePage, safeSize, startTime,
                    "Query contained only punctuation or special characters.", ranker.getName());
        }

        // 3. Process query terms through normalization, stop-word removal, and stemming
        List<String> queryTerms = textPipeline.processToTerms(sanitizedQuery);

        // Parse exact phrases enclosed in double quotes (e.g. "binary search")
        List<List<String>> exactPhrases = new ArrayList<>();
        java.util.regex.Pattern quotePattern = java.util.regex.Pattern.compile("\"([^\"]+)\"");
        java.util.regex.Matcher quoteMatcher = quotePattern.matcher(sanitizedQuery);
        boolean isExclusivePhraseQuery = false;
        while (quoteMatcher.find()) {
            String phraseContent = quoteMatcher.group(1).trim();
            List<String> pTerms = textPipeline.processToTerms(phraseContent);
            if (pTerms.size() >= 2) {
                exactPhrases.add(pTerms);
            }
        }
        if (!exactPhrases.isEmpty()) {
            String unquoted = sanitizedQuery.replaceAll("\"[^\"]*\"", " ").trim();
            isExclusivePhraseQuery = textPipeline.processToTerms(unquoted).isEmpty();
        }

        // Case D: Query had tokens, but every token was a stop-word (e.g., "the", "in and of", "to be or not to be")
        if (queryTerms.isEmpty()) {
            return emptyResponse(rawQuery, sanitizedQuery, searchMode, safePage, safeSize, startTime,
                    "Query contained only common stop words (e.g. 'the', 'is', 'at').", ranker.getName());
        }

        // 4. Candidate documents lookup across inverted index
        Set<Long> candidateDocIds = new HashSet<>();
        for (String term : queryTerms) {
            var pl = invertedIndex.getPostings(term);
            if (pl != null) {
                for (var p : pl.getAllPostings()) {
                    candidateDocIds.add(p.getDocId());
                }
            }
        }

        // 5. Score candidates with ranking strategy (TF-IDF or BM25)
        int fetchLimit = Math.max(100, safePage * safeSize);
        List<ScoredDocument> scoredDocs = ranker.rank(queryTerms, invertedIndex, fieldWeights, fetchLimit);

        // 5b. Exact phrase matching & proximity boosting using positional postings
        if (!exactPhrases.isEmpty() && !scoredDocs.isEmpty()) {
            List<ScoredDocument> phraseBoostedDocs = new ArrayList<>();
            for (ScoredDocument sd : scoredDocs) {
                int totalPhraseMatches = 0;
                for (List<String> phrase : exactPhrases) {
                    totalPhraseMatches += invertedIndex.countPhraseOccurrences(sd.getDocId(), phrase);
                }

                if (totalPhraseMatches > 0) {
                    Map<String, Double> termBreakdown = new HashMap<>(sd.getTermScores());
                    double phraseBonus = totalPhraseMatches * 5.0;
                    termBreakdown.put("phrase_match_boost", phraseBonus);
                    phraseBoostedDocs.add(new ScoredDocument(sd.getDocId(), sd.getScore() + phraseBonus, termBreakdown));
                } else if (!isExclusivePhraseQuery) {
                    // Non-exclusive query: keep document with base rank score
                    phraseBoostedDocs.add(sd);
                }
            }
            phraseBoostedDocs.sort(Comparator.naturalOrder());
            scoredDocs = phraseBoostedDocs;
        }

        // 6. Fuzzy Search Fallback:
        // When exact match yields zero or very few results (<= 1) and any query term is unknown,
        // search for closest vocabulary terms (Levenshtein distance <= 2).
        String didYouMean = null;
        boolean appliedFuzzyFallback = false;
        List<String> effectiveTerms = new ArrayList<>(queryTerms);

        if (scoredDocs.size() <= 1) {
            // Find "did you mean" suggestion
            Optional<String> suggestion = spellChecker.suggestForQuery(
                    sanitizedQuery, queryTerms, textPipeline.getTokenizer());
            if (suggestion.isPresent()) {
                didYouMean = suggestion.get();

                // If zero results, auto-include fuzzy suggested terms in retrieval
                if (scoredDocs.isEmpty()) {
                    List<String> suggestedTerms = textPipeline.processToTerms(didYouMean);
                    if (!suggestedTerms.isEmpty() && !suggestedTerms.equals(queryTerms)) {
                        List<ScoredDocument> fuzzyDocs = ranker.rank(suggestedTerms, invertedIndex, fieldWeights, fetchLimit);
                        if (!fuzzyDocs.isEmpty()) {
                            scoredDocs = fuzzyDocs;
                            effectiveTerms = suggestedTerms;
                            appliedFuzzyFallback = true;
                            // Add candidate doc ids from fuzzy terms
                            for (String ft : suggestedTerms) {
                                var pl = invertedIndex.getPostings(ft);
                                if (pl != null) {
                                    for (var p : pl.getAllPostings()) {
                                        candidateDocIds.add(p.getDocId());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Pagination
        int totalResults = scoredDocs.size();
        int fromIndex = (safePage - 1) * safeSize;
        int toIndex = Math.min(fromIndex + safeSize, totalResults);

        List<SearchResultDto> resultItems = new ArrayList<>();
        Set<String> highlightTerms = new HashSet<>();
        for (Token t : rawTokens) {
            String term = t.getTerm();
            if (!textPipeline.getStopWords().isStopWord(term.toLowerCase(Locale.ROOT))) {
                highlightTerms.add(term);
            }
        }
        if (appliedFuzzyFallback) {
            highlightTerms.addAll(effectiveTerms);
        } else if (highlightTerms.isEmpty()) {
            highlightTerms.addAll(queryTerms);
        }

        if (fromIndex < totalResults) {
            List<ScoredDocument> pageDocs = scoredDocs.subList(fromIndex, toIndex);
            for (ScoredDocument sd : pageDocs) {
                IndexedDocument doc = invertedIndex.getDocument(sd.getDocId());
                if (doc != null) {
                    String snippet = snippetGenerator.generateSnippet(doc.getContent(), highlightTerms);
                    if (snippet.isEmpty()) {
                        snippet = snippetGenerator.generateSnippet(doc.getDescription(), highlightTerms);
                    }
                    resultItems.add(new SearchResultDto(
                            doc.getId(),
                            doc.getTitle(),
                            doc.getUrl(),
                            doc.getDomain(),
                            snippet,
                            sd.getScore(),
                            sd.getMatchedTerms(),
                            sd.getTermScores()
                    ));
                }
            }
        }

        long executionTimeMs = System.currentTimeMillis() - startTime;

        // 8. Build transparency internals DTO
        Long topDocId = !scoredDocs.isEmpty() ? scoredDocs.get(0).getDocId() : null;
        Double topScore = !scoredDocs.isEmpty() ? scoredDocs.get(0).getScore() : null;
        Map<String, Double> topTermScores = !scoredDocs.isEmpty() ? scoredDocs.get(0).getTermScores() : Collections.emptyMap();

        String strategyLabel = ranker.getName().toUpperCase(Locale.ROOT) + " (Field Boosted)";
        if (appliedFuzzyFallback) {
            strategyLabel += " [Fuzzy Levenshtein Fallback -> '" + didYouMean + "']";
        }

        InternalsDto internals = new InternalsDto(
                sanitizedQuery,
                effectiveTerms,
                "Inverted Index (Positional Postings Lookup)",
                strategyLabel,
                candidateDocIds.size(),
                topDocId,
                topScore,
                topTermScores,
                executionTimeMs
        );

        logger.debug("Search query='{}' mode={} terms={} fuzzy={} candidates={} results={} time={}ms didYouMean={}",
                sanitizedQuery, searchMode, effectiveTerms, appliedFuzzyFallback, candidateDocIds.size(), totalResults, executionTimeMs, didYouMean);
        logger.info("Search executed: mode={} candidates={} results={} time={}ms",
                searchMode, candidateDocIds.size(), totalResults, executionTimeMs);

        return new SearchResponseDto(
                sanitizedQuery,
                totalResults,
                safePage,
                safeSize,
                executionTimeMs,
                searchMode,
                resultItems,
                internals,
                didYouMean
        );
    }

    /**
     * Basic input sanitization:
     * - Trims leading/trailing whitespace
     * - Removes dangerous non-printable or control characters
     * - Normalizes multiple consecutive whitespace characters to a single space
     * - Limits maximum query length to prevent ReDoS or resource abuse
     */
    public String sanitizeQuery(String query) {
        if (query == null) {
            return "";
        }
        // Remove ASCII/Unicode control characters (0x00 - 0x1F, 0x7F - 0x9F)
        String cleaned = query.replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", " ");
        // Collapse whitespace runs into single space
        cleaned = cleaned.replaceAll("\\s+", " ").trim();
        // Cap query length to reasonable maximum (250 chars)
        if (cleaned.length() > 250) {
            cleaned = cleaned.substring(0, 250).trim();
        }
        return cleaned;
    }

    private SearchResponseDto emptyResponse(String rawQuery, String queryToEcho, String mode, int page, int size,
                                           long startTime, String reason, String rankerName) {
        long elapsed = System.currentTimeMillis() - startTime;
        String displayQuery = (queryToEcho != null && !queryToEcho.isEmpty()) ? queryToEcho : (rawQuery != null ? rawQuery.trim() : "");
        InternalsDto emptyInternals = new InternalsDto(
                displayQuery,
                Collections.emptyList(),
                "Inverted Index",
                rankerName.toUpperCase(Locale.ROOT) + " (" + reason + ")",
                0,
                null,
                null,
                Collections.emptyMap(),
                elapsed
        );
        return new SearchResponseDto(
                displayQuery,
                0,
                page,
                size,
                elapsed,
                mode,
                Collections.emptyList(),
                emptyInternals,
                null
        );
    }

    public InvertedIndex getInvertedIndex() {
        return invertedIndex;
    }

    public TextPipeline getTextPipeline() {
        return textPipeline;
    }
}
