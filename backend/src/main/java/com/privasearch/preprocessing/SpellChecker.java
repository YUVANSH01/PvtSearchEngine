package com.privasearch.preprocessing;

import java.util.*;

/**
 * Edit-distance based spell checker that provides "Did You Mean?" suggestions.
 *
 * Algorithm: Damerau–Levenshtein distance (transpositions + insertions + deletions + substitutions).
 * The vocabulary of the inverted index serves as the correction dictionary —
 * meaning spell suggestions are domain-accurate (only known indexed terms are suggested).
 *
 * Optimization: Only considers vocabulary terms within an edit distance threshold.
 * Threshold is adaptive: distance 1 for short terms (≤4 chars), distance 2 for longer ones.
 *
 * Usage:
 *   spellChecker.initialize(invertedIndex.getVocabulary()); // call once after indexing
 *   Optional<String> suggestion = spellChecker.suggest("hashmmp");
 */
public class SpellChecker {

    private static final int MAX_EDIT_DISTANCE = 2;
    private static final int SHORT_TERM_LENGTH = 4;
    private static final int MIN_TERM_LENGTH = 3; // ignore very short terms for spell checking

    /** Indexed vocabulary used as the correction dictionary. */
    private Set<String> vocabulary = Collections.emptySet();

    public SpellChecker() {}

    /**
     * Initializes the spell checker with the current index vocabulary.
     * Should be called after indexing is complete or updated.
     */
    public void initialize(Set<String> vocabulary) {
        this.vocabulary = vocabulary != null ? Collections.unmodifiableSet(new HashSet<>(vocabulary)) : Collections.emptySet();
    }

    /**
     * Suggests a corrected spelling or closest vocabulary term for a query term (edit distance <= 2).
     *
     * @param term the raw or stemmed query term to check
     * @return an Optional containing the closest vocabulary term, or empty if none found
     */
    public Optional<String> suggest(String term) {
        if (term == null || term.length() < MIN_TERM_LENGTH || vocabulary.isEmpty()) {
            return Optional.empty();
        }

        String lower = term.toLowerCase(Locale.ROOT);

        // Exact match — no correction needed
        if (vocabulary.contains(lower)) {
            return Optional.empty();
        }

        int threshold = MAX_EDIT_DISTANCE; // max distance 2

        String bestCandidate = null;
        int bestDistance = Integer.MAX_VALUE;
        int bestFreqScore = 0; // prefer longer matches (heuristic for relevance)

        for (String candidate : vocabulary) {
            // Quick length filter: skip candidates far off in length
            if (Math.abs(candidate.length() - lower.length()) > threshold) {
                continue;
            }

            int dist = damerauLevenshtein(lower, candidate, threshold);
            if (dist < 0) continue; // exceeded threshold

            // Prefer closest distance (1 before 2), then longer candidate, then alphabetical
            if (dist < bestDistance || (dist == bestDistance && candidate.length() > bestFreqScore)) {
                bestDistance = dist;
                bestCandidate = candidate;
                bestFreqScore = candidate.length();
            }
        }

        return Optional.ofNullable(bestCandidate);
    }

    /**
     * Checks if a term exists exactly in the index vocabulary.
     */
    public boolean containsTerm(String term) {
        if (term == null || vocabulary.isEmpty()) return false;
        return vocabulary.contains(term.toLowerCase(Locale.ROOT));
    }

    public Set<String> getVocabulary() {
        return vocabulary;
    }

    /**
     * Suggests spell corrections for an entire query string.
     * Returns the query with OOV terms replaced by their nearest suggestion, if any.
     * Returns empty Optional if all query terms are in-vocabulary (no correction needed).
     *
     * @param rawQuery   the raw user query
     * @param queryTerms the preprocessed (stemmed, filtered) query terms
     * @param tokenizer  tokenizer to split raw query for individual term checking
     */
    public Optional<String> suggestForQuery(String rawQuery, List<String> queryTerms, Tokenizer tokenizer) {
        if (rawQuery == null || rawQuery.trim().isEmpty() || vocabulary.isEmpty()) {
            return Optional.empty();
        }

        List<Token> rawTokens = tokenizer.tokenize(rawQuery);
        if (rawTokens.isEmpty()) return Optional.empty();

        boolean hasSuggestion = false;
        StringBuilder suggestion = new StringBuilder();

        for (Token token : rawTokens) {
            String word = token.getTerm().toLowerCase(Locale.ROOT);
            Optional<String> fix = suggest(word);
            if (fix.isPresent()) {
                suggestion.append(fix.get());
                hasSuggestion = true;
            } else {
                suggestion.append(word);
            }
            suggestion.append(' ');
        }

        return hasSuggestion ? Optional.of(suggestion.toString().trim()) : Optional.empty();
    }

    /**
     * Computes the Damerau–Levenshtein distance between two strings.
     * Returns -1 if the distance exceeds the given threshold (early exit optimization).
     *
     * Damerau–Levenshtein extends classic Levenshtein by also counting transpositions
     * of two adjacent characters as a single operation (e.g., "teh" → "the" = distance 1).
     */
    private int damerauLevenshtein(String s, String t, int threshold) {
        int n = s.length();
        int m = t.length();

        // Quick check: if length difference alone exceeds threshold, bail early
        if (Math.abs(n - m) > threshold) return -1;

        // Use two-row DP for memory efficiency
        int[] prev2 = new int[m + 1]; // dp[i-2]
        int[] prev  = new int[m + 1]; // dp[i-1]
        int[] curr  = new int[m + 1]; // dp[i]

        for (int j = 0; j <= m; j++) prev[j] = j;

        for (int i = 1; i <= n; i++) {
            curr[0] = i;
            int rowMin = i;

            for (int j = 1; j <= m; j++) {
                int cost = s.charAt(i - 1) == t.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(curr[j - 1] + 1,                  // insertion
                          Math.min(prev[j] + 1,                       // deletion
                                   prev[j - 1] + cost));              // substitution

                // Transposition check (Damerau extension)
                if (i > 1 && j > 1 &&
                    s.charAt(i - 1) == t.charAt(j - 2) &&
                    s.charAt(i - 2) == t.charAt(j - 1)) {
                    curr[j] = Math.min(curr[j], prev2[j - 2] + cost);
                }
                rowMin = Math.min(rowMin, curr[j]);
            }

            // Early termination: no cell in this row can lead to a valid result
            if (rowMin > threshold) return -1;

            int[] temp = prev2;
            prev2 = prev;
            prev = curr;
            curr = temp;
        }

        int result = prev[m];
        return result <= threshold ? result : -1;
    }
}
