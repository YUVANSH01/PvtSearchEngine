package com.privasearch.search;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates dynamic text snippets from document content with highlighted query terms.
 * Finds the window of text with the maximum concentration of query terms.
 */
public class SnippetGenerator {

    private static final int DEFAULT_SNIPPET_LENGTH = 180;

    /**
     * Generates a highlighted HTML snippet from text centered around query terms.
     */
    public String generateSnippet(String text, Set<String> queryTerms, int targetLength) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }
        if (queryTerms == null || queryTerms.isEmpty()) {
            return truncate(text, targetLength);
        }

        String lowerText = text.toLowerCase(Locale.ROOT);

        // Find character positions of all query term occurrences
        List<int[]> occurrences = new ArrayList<>();
        for (String term : queryTerms) {
            if (term.length() <= 1) continue;
            int idx = 0;
            while ((idx = lowerText.indexOf(term.toLowerCase(Locale.ROOT), idx)) != -1) {
                occurrences.add(new int[]{idx, idx + term.length()});
                idx += term.length();
            }
        }

        if (occurrences.isEmpty()) {
            return truncate(text, targetLength);
        }

        // Find the window of length `targetLength` containing the most occurrences
        int bestStart = 0;
        int bestCount = 0;

        for (int[] occ : occurrences) {
            int candidateStart = Math.max(0, occ[0] - 40);
            int candidateEnd = Math.min(text.length(), candidateStart + targetLength);

            int count = 0;
            for (int[] o : occurrences) {
                if (o[0] >= candidateStart && o[1] <= candidateEnd) {
                    count++;
                }
            }

            if (count > bestCount) {
                bestCount = count;
                bestStart = candidateStart;
            }
        }

        int snippetEnd = Math.min(text.length(), bestStart + targetLength);

        // Adjust snippet boundaries to word boundaries
        if (bestStart > 0) {
            int spaceIdx = text.indexOf(' ', bestStart);
            if (spaceIdx != -1 && spaceIdx - bestStart < 25) {
                bestStart = spaceIdx + 1;
            }
        }
        if (snippetEnd < text.length()) {
            int spaceIdx = text.lastIndexOf(' ', snippetEnd);
            if (spaceIdx != -1 && snippetEnd - spaceIdx < 25) {
                snippetEnd = spaceIdx;
            }
        }

        String snippetRaw = text.substring(bestStart, snippetEnd);
        String highlighted = highlightTerms(snippetRaw, queryTerms);

        StringBuilder sb = new StringBuilder();
        if (bestStart > 0) {
            sb.append("... ");
        }
        sb.append(highlighted);
        if (snippetEnd < text.length()) {
            sb.append(" ...");
        }

        return sb.toString();
    }

    public String generateSnippet(String text, Set<String> queryTerms) {
        return generateSnippet(text, queryTerms, DEFAULT_SNIPPET_LENGTH);
    }

    private String highlightTerms(String text, Set<String> queryTerms) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (queryTerms == null || queryTerms.isEmpty()) {
            return escapeHtml(text);
        }

        // Build regex pattern matching any query term (case-insensitive, whole word where possible)
        StringBuilder patternBuilder = new StringBuilder();
        for (String term : queryTerms) {
            if (term == null || term.isBlank()) continue;
            if (patternBuilder.length() > 0) {
                patternBuilder.append("|");
            }
            patternBuilder.append("\\b").append(Pattern.quote(term.trim())).append("\\b");
        }

        if (patternBuilder.length() == 0) {
            return escapeHtml(text);
        }

        Pattern pattern = Pattern.compile(patternBuilder.toString(), Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);

        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        while (matcher.find()) {
            // Strictly HTML-escape preceding unhighlighted text to prevent XSS
            result.append(escapeHtml(text.substring(lastEnd, matcher.start())));
            // Strictly HTML-escape matched term inside safe <mark> tags
            result.append("<mark>")
                  .append(escapeHtml(matcher.group()))
                  .append("</mark>");
            lastEnd = matcher.end();
        }
        // HTML-escape trailing text
        result.append(escapeHtml(text.substring(lastEnd)));

        return result.toString();
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) {
            return escapeHtml(text);
        }
        int lastSpace = text.lastIndexOf(' ', maxLength);
        String cut = (lastSpace > 0 ? text.substring(0, lastSpace) : text.substring(0, maxLength)) + " ...";
        return escapeHtml(cut);
    }

    /**
     * Sanitizes raw text into safe HTML entities to prevent Cross-Site Scripting (XSS).
     */
    public String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
