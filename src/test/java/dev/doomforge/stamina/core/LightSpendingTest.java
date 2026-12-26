package dev.doomforge.stamina.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** What a roll costs does not hold the recovery back. */
class LightSpendingTest {
    private static final StaminaTuning T = StaminaTuning.defaults();

    @Test void itTakesTheCostAndRecoveryGoesOn() {
        var s = StaminaState.full(T);
        assertTrue(s.spendLightly(1.5f, 0, T));
        assertEquals(13.5f, s.amount());
        assertEquals(0, s.regenDelay());
    }
    @Test void aWaitAlreadyRunningStays() {
        var s = new StaminaState(5, 12);
        assertTrue(s.spendLightly(1.5f, 0, T));
        assertEquals(12, s.regenDelay());
    }
    @Test void refusesWhatItCannotPay() {
        var s = new StaminaState(1, 0);
        assertFalse(s.spendLightly(1.5f, 0, T));
        assertEquals(1, s.amount());
    }
    @Test void countsOnWhatIsAboutToCome() {
        assertTrue(new StaminaState(1.3f, 0).spendLightly(1.5f, 2, T));
    }
}
