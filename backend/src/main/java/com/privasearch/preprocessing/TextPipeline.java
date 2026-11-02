package com.privasearch.preprocessing;

import java.util.ArrayList;
import java.util.List;

/**
 * Text processing pipeline that coordinates tokenization, normalization,
 * stop-word removal, and stemming.
 */
public class TextPipeline {
    private final Tokenizer tokenizer;
    private final Normalizer normalizer;
    private final StopWords stopWords;
    private final PorterStemmer stemmer;

    public TextPipeline() {
        this.tokenizer = new Tokenizer();
        this.normalizer = new Normalizer();
        this.stopWords = new StopWords();
        this.stemmer = new PorterStemmer();
    }

    public TextPipeline(Tokenizer tokenizer, Normalizer normalizer, StopWords stopWords, PorterStemmer stemmer) {
        this.tokenizer = tokenizer;
        this.normalizer = normalizer;
        this.stopWords = stopWords;
        this.stemmer = stemmer;
    }

    /**
     * Processes raw text into a list of refined tokens with positions.
     *
     * @param text              the raw input text
     * @param applyStemming     whether to apply Porter stemming
     * @param filterStopWords   whether to remove stop words
     * @return list of processed Token objects preserving positions
     */
    public List<Token> process(String text, boolean applyStemming, boolean filterStopWords) {
        List<Token> rawTokens = tokenizer.tokenize(text);
        List<Token> result = new ArrayList<>();

        for (Token raw : rawTokens) {
            String term = normalizer.normalizeTerm(raw.getTerm());
            if (term.isEmpty()) {
                continue;
            }

            if (filterStopWords && stopWords.isStopWord(term)) {
                continue;
            }

            if (applyStemming) {
                term = stemmer.stem(term);
            }

            if (!term.isEmpty()) {
                result.add(new Token(term, raw.getPosition(), raw.getStartOffset(), raw.getEndOffset()));
            }
        }
        return result;
    }

    /**
     * Convenience method to extract a list of stemmed, stop-word filtered terms.
     */
    public List<String> processToTerms(String text) {
        List<Token> tokens = process(text, true, true);
        List<String> terms = new ArrayList<>(tokens.size());
        for (Token t : tokens) {
            terms.add(t.getTerm());
        }
        return terms;
    }

    /**
     * Processes a single query term for lookup: normalizes and stems.
     */
    public String processTerm(String term) {
        if (term == null) return "";
        String normalized = normalizer.normalizeTerm(term);
        if (normalized.isEmpty()) return "";
        return stemmer.stem(normalized);
    }

    public Tokenizer getTokenizer() {
        return tokenizer;
    }

    public Normalizer getNormalizer() {
        return normalizer;
    }

    public StopWords getStopWords() {
        return stopWords;
    }

    public PorterStemmer getStemmer() {
        return stemmer;
    }
}
