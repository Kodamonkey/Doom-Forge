package dev.doomforge.stamina.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class StaminaStateTest {
    static final StaminaTuning T = StaminaTuning.defaults();

    static StaminaState wait(StaminaState s, int ticks) {
        for (int i = 0; i < ticks; i++) s.tick(T);
        return s;
    }

    @Test void startsFull() { assertEquals(15f, StaminaState.full(T).amount()); }
    @Test void spendingTakesTheCost() {
        var s = StaminaState.full(T);
        assertTrue(s.spend(3f, T)); assertEquals(12f, s.amount()); assertEquals(20, s.regenDelay());
    }
    @Test void canSpendTheLastDrop() {
        var s = new StaminaState(3f, 0);
        assertTrue(s.spend(3f, T)); assertEquals(0f, s.amount());
    }
    @Test void refusesWhatItCannotPayAndChangesNothing() {
        var s = new StaminaState(2.9f, 0);
        assertFalse(s.spend(3f, T)); assertEquals(2.9f, s.amount()); assertEquals(0, s.regenDelay());
    }
    @Test void waitsTwentyTicksThenGivesThreePerSecond() {
        var s = StaminaState.full(T); s.spend(9f, T);
        assertEquals(6f, wait(s, 20).amount());
        assertEquals(6.15f, wait(s, 1).amount(), 1e-4);
        assertEquals(9f, wait(s, 19).amount(), 1e-3);
    }
    @Test void spendingAgainStartsTheWaitOver() {
        var s = StaminaState.full(T); s.spend(3f, T); wait(s, 15); s.spend(3f, T);
        assertEquals(9f, wait(s, 20).amount());
    }
    @Test void fullAgainIsExactlyTheMaximum() {
        var s = StaminaState.full(T); s.spend(3f, T);
        assertEquals(15f, wait(s, 200).amount());
    }
    @Test void aCrumbOfRoundingStillPays() {
        var s = new StaminaState(2.9995f, 0);
        assertTrue(s.spend(3f, T)); assertEquals(0f, s.amount());
        assertFalse(StaminaState.covers(2.99f, 3f));
    }
    @Test void aFreeMoveDoesNotStopTheRecovery() {
        var s = new StaminaState(5f, 0);
        assertTrue(s.spend(0f, T)); assertEquals(5f, s.amount()); assertEquals(0, s.regenDelay());
    }
    @Test void aRequestThatRunsAheadOfTheServerIsPaidWithWhatIsThere() {
        var s = new StaminaState(2.75f, 0);
        assertFalse(s.spend(3f, 1, T), "one tick brings 0.15");
        assertTrue(s.spend(3f, 2, T)); assertEquals(0f, s.amount()); assertEquals(20, s.regenDelay());
    }
    @Test void nothingComesBackBehindARaisedGuard() {
        var s = StaminaState.full(T); s.spend(3f, T);
        for (int i = 0; i < 60; i++) s.tick(false, T);
        assertEquals(12f, s.amount());
        s.tick(T);
        assertEquals(12.15f, s.amount(), 1e-4);
    }
    @Test void drainingEmptiesItAndRestoringStopsAtTheTop() {
        var s = StaminaState.full(T); s.drain(T);
        assertEquals(0f, s.amount()); assertEquals(20, s.regenDelay());
        s.restore(3f, T); assertEquals(3f, s.amount());
        s.restore(99f, T); assertEquals(15f, s.amount());
    }
    @Test void cleansBadValues() {
        assertEquals(0f, new StaminaState(Float.NaN, -4).amount());
        assertEquals(0, new StaminaState(Float.NaN, -4).regenDelay());
        assertEquals(0f, new StaminaState(-5f, 0).amount());
        var s = new StaminaState(99f, 0); s.clampTo(T); assertEquals(15f, s.amount());
    }

    @Test void whatIsTakenDoesNotHoldTheRecoveryBack() {
        var s = StaminaState.full(T); s.spend(3f, T);
        for (int i = 0; i < 20; i++) s.tick(T);
        assertTrue(s.take(1f, 0, T));
        assertEquals(11f, s.amount(), 1e-4); assertEquals(0, s.regenDelay());
        s.tick(T);
        assertEquals(11.15f, s.amount(), 1e-4);
        assertFalse(s.take(12f, 0, T));
        assertEquals(11.15f, s.amount(), 1e-4);
    }
}
