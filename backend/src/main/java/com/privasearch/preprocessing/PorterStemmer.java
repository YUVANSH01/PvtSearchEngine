package com.privasearch.preprocessing;

/**
 * Implementation of Martin Porter's 1980 Stemming Algorithm from scratch.
 * Reference: Porter, M. "An algorithm for suffix stripping." Program 14.3 (1980): 130-137.
 *
 * Transforms inflected or derived words into their root/base form (stem),
 * enabling matching across grammatical variations (e.g., "searching", "searched", "searches" -> "search").
 */
public class PorterStemmer {

    private char[] b;
    private int i;     // offset into b
    private int i_end; // offset to end of stemmed word
    private int j;     // a general offset into the string
    private int k;

    public PorterStemmer() {
        b = new char[50];
        i = 0;
        i_end = 0;
    }

    /**
     * Stems a single word and returns the stemmed string.
     */
    public synchronized String stem(String word) {
        if (word == null || word.length() <= 2) {
            return word == null ? "" : word.toLowerCase();
        }

        String lower = word.toLowerCase();
        int len = lower.length();
        if (len > b.length) {
            b = new char[len + 20];
        }

        for (int c = 0; c < len; c++) {
            b[c] = lower.charAt(c);
        }
        i = len;
        i_end = len;

        step1();
        step2();
        step3();
        step4();
        step5();

        return new String(b, 0, i_end);
    }

    private boolean isConsonant(int idx) {
        char ch = b[idx];
        if (ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u') {
            return false;
        }
        if (ch == 'y') {
            return (idx == 0) || !isConsonant(idx - 1);
        }
        return true;
    }

    /**
     * Measure m: counts the number of VC transitions.
     * [C](VC)^m[V]
     */
    private int measure() {
        int n = 0;
        int idx = 0;
        while (true) {
            if (idx > j) return n;
            if (!isConsonant(idx)) break;
            idx++;
        }
        idx++;
        while (true) {
            while (true) {
                if (idx > j) return n;
                if (isConsonant(idx)) break;
                idx++;
            }
            idx++;
            n++;
            while (true) {
                if (idx > j) return n;
                if (!isConsonant(idx)) break;
                idx++;
            }
            idx++;
        }
    }

    private boolean vowelInStem() {
        for (int idx = 0; idx <= j; idx++) {
            if (!isConsonant(idx)) {
                return true;
            }
        }
        return false;
    }

    private boolean doubleConsonant(int idx) {
        if (idx < 1) return false;
        if (b[idx] != b[idx - 1]) return false;
        return isConsonant(idx);
    }

    /**
     * cvc(i) is true <=> i-2,i-1,i has the form consonant - vowel - consonant
     * and also if the second c is not 'w', 'x' or 'y'.
     */
    private boolean cvc(int idx) {
        if (idx < 2 || !isConsonant(idx) || isConsonant(idx - 1) || !isConsonant(idx - 2)) {
            return false;
        }
        char ch = b[idx];
        return ch != 'w' && ch != 'x' && ch != 'y';
    }

    private boolean ends(String s) {
        int l = s.length();
        int o = k - l + 1;
        if (o < 0) return false;
        for (int idx = 0; idx < l; idx++) {
            if (b[o + idx] != s.charAt(idx)) return false;
        }
        j = k - l;
        return true;
    }

    private void setto(String s) {
        int l = s.length();
        int o = j + 1;
        for (int idx = 0; idx < l; idx++) {
            b[o + idx] = s.charAt(idx);
        }
        k = j + l;
    }

    private void r(String s) {
        if (measure() > 0) {
            setto(s);
        }
    }

    /**
     * Step 1 deals with plurals and past participles:
     * 1a: sses -> ss, ies -> i, ss -> ss, s -> null
     * 1b: eed, ed, ing
     * 1c: y -> i
     */
    private void step1() {
        k = i - 1;
        if (b[k] == 's') {
            if (ends("sses")) {
                k -= 2;
            } else if (ends("ies")) {
                setto("i");
            } else if (b[k - 1] != 's') {
                k--;
            }
        }
        if (ends("eed")) {
            if (measure() > 0) k--;
        } else if ((ends("ed") || ends("ing")) && vowelInStem()) {
            k = j;
            if (ends("at")) {
                setto("ate");
            } else if (ends("bl")) {
                setto("ble");
            } else if (ends("iz")) {
                setto("ize");
            } else if (doubleConsonant(k)) {
                k--;
                char ch = b[k];
                if (ch == 'l' || ch == 's' || ch == 'z') {
                    k++;
                }
            } else if (measure() == 1 && cvc(k)) {
                setto("e");
            }
        }
        if (ends("y") && vowelInStem()) {
            b[k] = 'i';
        }
    }

    /**
     * Step 2 maps double suffices to single ones (e.g., -ization -> -ize).
     */
    private void step2() {
        if (ends("ational")) { r("ate"); return; }
        if (ends("tional")) { r("tion"); return; }
        if (ends("enci")) { r("ence"); return; }
        if (ends("anci")) { r("ance"); return; }
        if (ends("izer")) { r("ize"); return; }
        if (ends("bli")) { r("ble"); return; }
        if (ends("alli")) { r("al"); return; }
        if (ends("entli")) { r("ent"); return; }
        if (ends("eli")) { r("e"); return; }
        if (ends("ousli")) { r("ous"); return; }
        if (ends("ization")) { r("ize"); return; }
        if (ends("ation")) { r("ate"); return; }
        if (ends("ator")) { r("ate"); return; }
        if (ends("alism")) { r("al"); return; }
        if (ends("iveness")) { r("ive"); return; }
        if (ends("fulness")) { r("ful"); return; }
        if (ends("ousness")) { r("ous"); return; }
        if (ends("aliti")) { r("al"); return; }
        if (ends("iviti")) { r("ive"); return; }
        if (ends("biliti")) { r("ble"); return; }
    }

    /**
     * Step 3 deals with -ic-, -full, -ness etc.
     */
    private void step3() {
        if (ends("icate")) { r("ic"); return; }
        if (ends("ative")) { r(""); return; }
        if (ends("alize")) { r("al"); return; }
        if (ends("iciti")) { r("ic"); return; }
        if (ends("ical")) { r("ic"); return; }
        if (ends("ful")) { r(""); return; }
        if (ends("ness")) { r(""); return; }
    }

    /**
     * Step 4 takes off -ant, -ence etc., in context <c>vcvc...
     */
    private void step4() {
        switch (b[k - 1]) {
            case 'a':
                if (ends("al")) break; return;
            case 'c':
                if (ends("ance") || ends("ence")) break; return;
            case 'e':
                if (ends("er")) break; return;
            case 'i':
                if (ends("ic")) break; return;
            case 'l':
                if (ends("able") || ends("ible")) break; return;
            case 'n':
                if (ends("ant") || ends("ement") || ends("ment") || ends("ent")) break; return;
            case 'o':
                if (ends("ion") && j >= 0 && (b[j] == 's' || b[j] == 't')) break;
                if (ends("ou")) break; return;
            case 's':
                if (ends("ism")) break; return;
            case 't':
                if (ends("ate") || ends("iti")) break; return;
            case 'u':
                if (ends("ous")) break; return;
            case 'v':
                if (ends("ive")) break; return;
            case 'z':
                if (ends("ize")) break; return;
            default:
                return;
        }
        if (measure() > 1) {
            k = j;
        }
    }

    /**
     * Step 5 removes a final -e if m() > 1, and changes -ll to -l if m() > 1.
     */
    private void step5() {
        j = k;
        if (b[k] == 'e') {
            int a = measure();
            if (a > 1 || (a == 1 && !cvc(k - 1))) {
                k--;
            }
        }
        if (b[k] == 'l' && doubleConsonant(k) && measure() > 1) {
            k--;
        }
        i_end = k + 1;
        i = i_end;
    }
}
