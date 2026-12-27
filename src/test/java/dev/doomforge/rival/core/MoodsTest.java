package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MoodsTest {
    private static final Moods.Tuning T = Moods.Tuning.defaults();
    private final Moods moods = new Moods();
    private long now = 1000;

    private Mood pass(int ticks, boolean target, boolean reaches, boolean shielded, double fromHome) {
        return pass(ticks, target, reaches, shielded, fromHome, fromHome);
    }

    private Mood pass(int ticks, boolean target, boolean reaches, boolean shielded, double fromHome, double strayed) {
        for (int i = 0; i < ticks; i++) {
            moods.update(++now, new Moods.Facts(target, reaches, shielded, fromHome, strayed, true), T);
        }
        return moods.mood();
    }

    @Test
    void looksForAWhileBeforeItFights() {
        assertEquals(Mood.IDLE, pass(5, false, false, false, 0));
        assertEquals(Mood.STARING, pass(30, true, true, false, 0));
        assertEquals(Mood.FIGHTING, pass(1, true, true, false, 0));
    }

    @Test
    void aBlowWakesIt() {
        pass(3, true, true, false, 0);
        moods.provoked(now);
        assertEquals(Mood.FIGHTING, moods.mood());
    }

    @Test
    void hidesFromWhomItCannotReachAndComesBack() {
        pass(40, true, true, false, 0);
        assertEquals(Mood.FIGHTING, pass(99, true, false, false, 0));
        assertEquals(Mood.HIDING, pass(1, true, false, false, 0));
        assertEquals(Mood.FIGHTING, pass(1, true, true, false, 0));
    }

    @Test
    void farnessIsNotBeingOutOfReach() {
        pass(40, true, true, false, 0);
        assertEquals(Mood.BESIEGING, pass(400, true, false, true, 0));
        assertEquals(Mood.FIGHTING, pass(1, true, false, false, 0));
    }

    @Test
    void doesNotGoFarFromItsPlace() {
        pass(40, true, true, false, 10);
        assertEquals(Mood.RETURNING, pass(1, true, true, false, 24.5));
        assertEquals(Mood.RETURNING, pass(50, true, true, false, 5));
        assertEquals(Mood.FIGHTING, pass(1, true, true, false, 1), "It still remembers them.");
    }

    /** Where a path ends is up to two blocks from where it was asked for. */
    @Test
    void isHomeAsSoonAsAPathCanTakeIt() {
        pass(40, true, true, false, 0);
        assertEquals(Mood.RETURNING, pass(1, false, false, false, 10));
        assertEquals(Mood.IDLE, pass(1, false, false, false, 2.1));
    }

    @Test
    void oneWithAHallGoesToTheMiddleOfIt() {
        Moods.Tuning hall = new Moods.Tuning(30, 100, 24, 1.5);
        pass(40, true, true, false, 10);
        assertEquals(Mood.RETURNING, moods.update(++now, new Moods.Facts(false, false, false, 2.1, 0, true), hall));
        assertEquals(Mood.IDLE, moods.update(++now, new Moods.Facts(false, false, false, 1.4, 0, true), hall));
    }

    @Test
    void farFromItsPlaceItFightsOnIfNobodyTookItThere() {
        pass(40, true, true, false, 10);
        assertEquals(Mood.FIGHTING, pass(200, true, true, false, 90, 3));
        assertEquals(Mood.RETURNING, pass(1, false, false, false, 90, 3), "With nobody left it still goes back.");
        assertEquals(Mood.RETURNING, pass(50, false, false, false, 60, 0));
    }

    @Test
    void goesHomeWhenEverybodyHasLeft() {
        pass(40, true, true, false, 10);
        assertEquals(Mood.RETURNING, pass(1, false, false, false, 10));
        assertEquals(Mood.IDLE, pass(1, false, false, false, 1));
        pass(300, false, false, false, 0);
        assertEquals(Mood.STARING, pass(1, true, true, false, 0));
    }
}
