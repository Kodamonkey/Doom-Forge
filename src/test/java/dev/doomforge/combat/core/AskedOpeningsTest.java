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
