package com.privasearch.search;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class SnippetSecurityTest {

    private SnippetGenerator snippetGenerator;

    @BeforeEach
    public void setUp() {
        snippetGenerator = new SnippetGenerator();
    }

    @Test
    public void testMaliciousScriptTagsAreEscaped() {
        String unsafeContent = "Introduction to Java. <script>alert('XSS-ATTACK');</script> HashMap is fast.";
        String snippet = snippetGenerator.generateSnippet(unsafeContent, Set.of("java", "hashmap"));

        assertFalse(snippet.contains("<script>"), "Raw <script> tags must not exist in snippet");
        assertFalse(snippet.contains("</script>"), "Raw </script> tags must not exist in snippet");
        assertTrue(snippet.contains("&lt;script&gt;alert(&#39;XSS-ATTACK&#39;);&lt;/script&gt;"),
                "Script tag must be safely converted to HTML entities");
        assertTrue(snippet.contains("<mark>"), "Matched search terms should still be marked");
    }

    @Test
    public void testImgOnErrorPayloadIsEscaped() {
        String unsafeContent = "okapi bm25 <img src=x onerror=alert(document.cookie)> algorithm.";
        String snippet = snippetGenerator.generateSnippet(unsafeContent, Set.of("bm25", "okapi"));

        assertFalse(snippet.contains("<img"), "Raw <img> tag must not be rendered");
        assertTrue(snippet.contains("&lt;img src=x onerror=alert(document.cookie)&gt;"),
                "Image tag must be escaped");
        assertTrue(snippet.contains("<mark>"), "Matched terms must be wrapped in mark tags");
    }

    @Test
    public void testTruncatedSnippetWithoutMatchesIsEscaped() {
        String unsafeContent = "<svg onload=alert(1)> Some very long text without any matching search terms.";
        String snippet = snippetGenerator.generateSnippet(unsafeContent, Set.of("unmatchedterm"));

        assertFalse(snippet.contains("<svg"), "Truncated snippet must not leak raw tags");
        assertTrue(snippet.contains("&lt;svg onload=alert(1)&gt;"), "Tags in truncated text must be escaped");
    }
}
