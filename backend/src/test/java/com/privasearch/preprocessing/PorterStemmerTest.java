package com.privasearch.preprocessing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PorterStemmerTest {

    private PorterStemmer stemmer;

    @BeforeEach
    public void setUp() {
        stemmer = new PorterStemmer();
    }

    @Test
    public void testPluralAndPastTenseStemming() {
        assertEquals("caress", stemmer.stem("caresses"));
        assertEquals("poni", stemmer.stem("ponies"));
        assertEquals("ti", stemmer.stem("ties"));
        assertEquals("cat", stemmer.stem("cats"));
        assertEquals("feed", stemmer.stem("feed"));
        assertEquals("agre", stemmer.stem("agreed"));
        assertEquals("hop", stemmer.stem("hopped"));
        assertEquals("tan", stemmer.stem("tanned"));
        assertEquals("fall", stemmer.stem("falling"));
        assertEquals("hiss", stemmer.stem("hissing"));
        assertEquals("fizz", stemmer.stem("fizzing"));
    }

    @Test
    public void testStep2And3Derivations() {
        assertEquals("relat", stemmer.stem("relational"));
        assertEquals("condit", stemmer.stem("conditional"));
        assertEquals("sensibl", stemmer.stem("sensibility"));
        assertEquals("decis", stemmer.stem("decisiveness"));
        assertEquals("hope", stemmer.stem("hopefulness"));
        assertEquals("electr", stemmer.stem("electrical"));
        assertEquals("good", stemmer.stem("goodness"));
    }

    @Test
    public void testSearchRelatedTerms() {
        assertEquals("search", stemmer.stem("search"));
        assertEquals("search", stemmer.stem("searching"));
        assertEquals("search", stemmer.stem("searched"));
        assertEquals("search", stemmer.stem("searches"));
        assertEquals("retriev", stemmer.stem("retrieval"));
        assertEquals("retriev", stemmer.stem("retrieve"));
        assertEquals("retriev", stemmer.stem("retrieved"));
    }

    @Test
    public void testEdgeCases() {
        assertEquals("", stemmer.stem(""));
        assertEquals("a", stemmer.stem("a"));
        assertEquals("in", stemmer.stem("in"));
        assertEquals("the", stemmer.stem("the"));
    }
}
