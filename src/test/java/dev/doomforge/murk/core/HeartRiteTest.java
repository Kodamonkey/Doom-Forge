package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.murk.core.HeartRite.Event;
import dev.doomforge.murk.core.HeartRite.Phase;
import org.junit.jupiter.api.Test;

class HeartRiteTest {
    private static Event rise(HeartRite rite) {
        for (int i = 1; i < HeartRite.RISE_TICKS; i++) {
            assertEquals(Event.NONE, rite.tick(true, true, 0));
        }
        return rite.tick(true, true, 0);
    }

    @Test void twoWavesAndItOpens() {
        HeartRite rite = new HeartRite(2);
        assertEquals(Event.NONE, rite.tick(false, false, 0));
        assertEquals(Event.MARK, rite.tick(true, true, 0));
        assertEquals(Event.SPAWN, rise(rite));
        assertEquals(Event.NONE, rite.tick(true, true, 3));
        assertEquals(Event.MARK, rite.tick(true, true, 0));
        assertEquals(1, rite.wave());
        assertEquals(Event.SPAWN, rise(rite));
        assertEquals(Event.NONE, rite.tick(true, true, 1));
        assertEquals(Event.OPEN, rite.tick(true, true, 0));
        assertEquals(Phase.OPEN, rite.phase());
        assertEquals(Event.NONE, rite.tick(true, true, 0));
    }

    @Test void leftAloneItSleepsAgainFromTheStart() {
        HeartRite rite = new HeartRite(2, Phase.FIGHT, 1);
        for (int i = 1; i < HeartRite.LEFT_ALONE_TICKS; i++) {
            assertEquals(Event.NONE, rite.tick(false, false, 2));
        }
        assertEquals(Event.SLEEP, rite.tick(false, false, 2));
        assertEquals(Phase.SEALED, rite.phase());
        assertEquals(0, rite.wave());
        assertEquals(Event.MARK, rite.tick(true, true, 0));
    }

    @Test void aMomentAwayDoesNotCount() {
        HeartRite rite = new HeartRite(2, Phase.FIGHT, 0);
        for (int i = 0; i < 3 * HeartRite.LEFT_ALONE_TICKS; i++) {
            assertEquals(Event.NONE, rite.tick(false, i % 100 == 0, 2));
        }
    }

    @Test void aFightNobodyCanWinIsLeftAtOnce() {
        for (Phase phase : new Phase[] {Phase.RISING, Phase.FIGHT}) {
            HeartRite rite = new HeartRite(2, phase, 1);
            assertEquals(Event.SLEEP, rite.abandon());
            assertEquals(Phase.SEALED, rite.phase());
            assertEquals(0, rite.wave());
            assertEquals(Event.NONE, rite.abandon());
        }
    }

    @Test void aWaveThatGotLostComesOutAgain() {
        HeartRite rite = new HeartRite(2, Phase.FIGHT, 1);
        assertEquals(Event.MARK, rite.again());
        assertEquals(1, rite.wave());
        assertEquals(Event.NONE, rite.again());
        assertEquals(Event.SPAWN, rise(rite));
        assertEquals(Event.OPEN, rite.tick(true, true, 0));
        assertEquals(Event.NONE, rite.again());
    }

    @Test void onceOpenItStaysOpen() {
        HeartRite rite = new HeartRite(2, Phase.OPEN, 1);
        assertEquals(Event.NONE, rite.abandon());
        for (int i = 0; i < 2 * HeartRite.LEFT_ALONE_TICKS; i++) {
            assertEquals(Event.NONE, rite.tick(false, false, 0));
        }
    }
}
