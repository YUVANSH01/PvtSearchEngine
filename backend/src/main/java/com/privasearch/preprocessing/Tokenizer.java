package com.privasearch.preprocessing;

import java.util.ArrayList;
import java.util.List;

/**
 * Tokenizer that splits text into word and number tokens while tracking
 * 0-indexed token positions and character offsets in the original text.
 */
public class Tokenizer {

    /**
     * Tokenizes the given text into a list of Token objects.
     * Sequences of alphanumeric characters form tokens.
     */
    public List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return tokens;
        }

        int length = text.length();
        int tokenStart = -1;
        int position = 0;

        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            boolean isAlphaNum = Character.isLetterOrDigit(c);

            if (isAlphaNum) {
                if (tokenStart == -1) {
                    tokenStart = i;
                }
            } else {
                if (tokenStart != -1) {
                    String term = text.substring(tokenStart, i);
                    tokens.add(new Token(term, position++, tokenStart, i));
                    tokenStart = -1;
                }
            }
        }

        // Catch trailing token if text ended with alphanumeric
        if (tokenStart != -1) {
            String term = text.substring(tokenStart, length);
            tokens.add(new Token(term, position++, tokenStart, length));
        }

        return tokens;
    }
}
