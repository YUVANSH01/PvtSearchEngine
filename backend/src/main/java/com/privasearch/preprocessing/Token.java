package com.privasearch.preprocessing;

import java.util.Objects;

/**
 * Represents an individual token extracted from text, with its term value,
 * zero-indexed token position in the document/field, and character offsets.
 */
public class Token {
    private final String term;
    private final int position;
    private final int startOffset;
    private final int endOffset;

    public Token(String term, int position, int startOffset, int endOffset) {
        this.term = term;
        this.position = position;
        this.startOffset = startOffset;
        this.endOffset = endOffset;
    }

    public Token(String term, int position) {
        this(term, position, -1, -1);
    }

    public String getTerm() {
        return term;
    }

    public int getPosition() {
        return position;
    }

    public int getStartOffset() {
        return startOffset;
    }

    public int getEndOffset() {
        return endOffset;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Token token = (Token) o;
        return position == token.position &&
                startOffset == token.startOffset &&
                endOffset == token.endOffset &&
                Objects.equals(term, token.term);
    }

    @Override
    public int hashCode() {
        return Objects.hash(term, position, startOffset, endOffset);
    }

    @Override
    public String toString() {
        return "Token{" +
                "term='" + term + '\'' +
                ", pos=" + position +
                (startOffset >= 0 ? ", [" + startOffset + ":" + endOffset + "]" : "") +
                '}';
    }
}
