package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.murk.core.BreathKey.Action;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BreathKeyTest {
    /** Down for this many ticks, and then up for three. */
    private static List<Action> press(int down) {
        BreathKey key = new BreathKey();
        List<Action> all = new ArrayList<>();
        for (int i = 0; i < down; i++) {
            all.add(key.tick(true, i == 0));
        }
        for (int i = 0; i < 3; i++) {
            all.add(key.tick(false, false));
        }
        all.removeIf(a -> a == Action.NONE);
        return all;
    }

    @Test void aTapBlowsAndHoldingHushes() {
        for (int down = 1; down < BreathKey.HOLDS; down++) {
            assertEquals(List.of(Action.BLOW), press(down));
        }
        for (int down = BreathKey.HOLDS; down < 40; down++) {
            assertEquals(List.of(Action.HOLD, Action.LET_GO), press(down));
        }
    }

    @Test void aTapShorterThanATickCounts() {
        BreathKey key = new BreathKey();
        assertEquals(Action.BLOW, key.tick(false, true));
        assertEquals(Action.NONE, key.tick(false, false));
    }

    @Test void aScreenLetsGoAndNeverBlows() {
        BreathKey key = new BreathKey();
        key.tick(true, true);
        assertEquals(Action.NONE, key.drop());
        assertEquals(Action.NONE, key.tick(false, false));
        for (int i = 0; i < BreathKey.HOLDS; i++) {
            key.tick(true, i == 0);
        }
        assertEquals(Action.LET_GO, key.drop());
        assertEquals(Action.NONE, key.drop());
    }
}
