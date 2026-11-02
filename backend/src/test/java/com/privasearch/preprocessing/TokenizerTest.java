package com.privasearch.preprocessing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class TokenizerTest {

    private Tokenizer tokenizer;
    private TextPipeline pipeline;

    @BeforeEach
    public void setUp() {
        tokenizer = new Tokenizer();
        pipeline = new TextPipeline();
    }

    @Test
    public void testTokenizeSimpleSentence() {
        String text = "Java HashMap is a fast data structure!";
        List<Token> tokens = tokenizer.tokenize(text);

        assertEquals(7, tokens.size());
        assertEquals("Java", tokens.get(0).getTerm());
        assertEquals(0, tokens.get(0).getPosition());
        assertEquals(0, tokens.get(0).getStartOffset());
        assertEquals(4, tokens.get(0).getEndOffset());

        assertEquals("HashMap", tokens.get(1).getTerm());
        assertEquals(1, tokens.get(1).getPosition());

        assertEquals("structure", tokens.get(6).getTerm());
        assertEquals(6, tokens.get(6).getPosition());
    }

    @Test
    public void testPipelineWithStopWordsAndStemming() {
        String text = "The quick brown foxes are jumping over lazy dogs.";
        List<String> terms = pipeline.processToTerms(text);

        // 'the', 'are', 'over' are stop words and should be filtered out
        assertFalse(terms.contains("the"));
        assertFalse(terms.contains("are"));
        assertFalse(terms.contains("over"));

        // 'foxes' stemmed to 'fox', 'jumping' to 'jump', 'dogs' to 'dog'
        assertTrue(terms.contains("quick"));
        assertTrue(terms.contains("brown"));
        assertTrue(terms.contains("fox"));
        assertTrue(terms.contains("jump"));
        assertTrue(terms.contains("lazi"));
        assertTrue(terms.contains("dog"));
    }

    @Test
    public void testEmptyAndSpecialCharacters() {
        assertEquals(0, tokenizer.tokenize("").size());
        assertEquals(0, tokenizer.tokenize("   !!! ??? ---   ").size());

        List<Token> tokens = tokenizer.tokenize("C++ vs Java: O(log N)");
        assertEquals(6, tokens.size());
        assertEquals("C", tokens.get(0).getTerm());
        assertEquals("vs", tokens.get(1).getTerm());
        assertEquals("Java", tokens.get(2).getTerm());
        assertEquals("O", tokens.get(3).getTerm());
        assertEquals("log", tokens.get(4).getTerm());
    }
}
