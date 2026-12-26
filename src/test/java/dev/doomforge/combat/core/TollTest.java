package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TollTest {
    private static final ComboTuning T = ComboTuning.defaults();
    private static final Set<ComboFlag> FREE = EnumSet.noneOf(ComboFlag.class);
    private final ComboState combo = new ComboState();

    private void press(long now, int seq, Move move) {
        combo.press(now, seq, StrikeOrder.of(move), FREE, MoveTable.SWORD, T, false);
    }

    @Test void readsTheStrikeInProgress() {
        press(100, 1, Move.CHAIN);
        assertEquals(new Toll(8, 0), Toll.of(combo, false));
        combo.tick(105, FREE, T, false);
        press(105, 2, Move.CHAIN);
        combo.tick(107, FREE, T, false);
        assertEquals(new Toll(12, 4), Toll.of(combo, false), "on the beat");
    }
    @Test void aStrikeOfAMovementAlsoCountsOnABareBody() {
        press(100, 1, Move.DASH);
        assertEquals(new Toll(12, 6), Toll.of(combo, false));
    }
    @Test void theCriticalAfterAParryTakesHalf() {
        press(100, 1, Move.CRITICAL);
        assertEquals(new Toll(60, 30), Toll.of(combo, false));
        assertEquals(new Toll(60, 15), Toll.of(combo, true));
    }
}
