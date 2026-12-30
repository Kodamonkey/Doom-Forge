package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AskedOpeningsTest {
    private final AskedOpenings asked = new AskedOpenings();

    @Test
    void eachOpeningIsWorthOneCritical() {
        asked.ask(7, 100, 1);
        assertTrue(asked.has(7, 100));
        assertFalse(asked.has(7, 140), "the next one of the same creature");
        asked.refused(1);
        assertFalse(asked.has(7, 100));
    }

    /** One asked for before it was seen is the first that is seen of that creature. */
    @Test
    void oneThatWasGuessedIsTheFirstToBeSeen() {
        asked.ask(7, AskedOpenings.GUESSED, 1);
        assertFalse(asked.has(8, 100));
        assertTrue(asked.has(7, 100));
        assertTrue(asked.has(7, 100));
        assertFalse(asked.has(7, 140), "the next one of the same creature");
    }

    @Test
    void aGuessThatCameToNothingTakesNoneFromTheNext() {
        asked.ask(7, AskedOpenings.GUESSED, 1);
        asked.refused(1);
        assertFalse(asked.has(7, 100));
        asked.ask(7, AskedOpenings.GUESSED, 2);
        asked.ask(8, 90, 3);
        asked.forgetGuesses();
        assertFalse(asked.has(7, 100));
        assertTrue(asked.has(8, 90));
    }

    /** Nobody comes back with the same number: those of the dead would stay for the whole session. */
    @Test
    void onlyTheLastOnesAreKept() {
        for (int foe = 0; foe < 1000; foe++) {
            asked.ask(foe, 100 + foe, foe);
        }
        long kept = java.util.stream.IntStream.range(0, 1000).filter(foe -> asked.has(foe, 100 + foe)).count();
        assertTrue(kept >= 16 && kept <= 64, "kept " + kept);
        assertTrue(asked.has(999, 1099));
    }

    @Test
    void askingAgainKeepsItAsTheNewest() {
        asked.ask(0, 100, 0);
        for (int foe = 1; foe < 1000; foe++) {
            asked.ask(foe, 100, foe);
            asked.ask(0, 100 + foe, foe);
        }
        assertTrue(asked.has(0, 1099));
    }
}
