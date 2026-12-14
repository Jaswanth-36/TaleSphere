package com.talesphere;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class WordCountTest {
    private static int words(String s) { return s == null || s.isBlank() ? 0 : s.trim().split("\\s+").length; }

    @Test void countsWordsAcrossScripts() {
        assertEquals(3, words("hello brave world"));
        assertEquals(3, words("  తెలుగు   కథ   సంకలనం "));
        assertEquals(2, words("हिंदी कहानी"));
        assertEquals(0, words("   "));
    }
}
