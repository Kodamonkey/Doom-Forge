package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TrophyTuningTest {
    @Test void theEdgeThrowsItsCutOnTheThirdHitAndTheCritical() {
        assertFalse(TrophyTuning.throwsCut(0, true, false));
        assertFalse(TrophyTuning.throwsCut(1, true, false));
        assertTrue(TrophyTuning.throwsCut(2, true, false));
        assertTrue(TrophyTuning.throwsCut(ComboState.CRITICAL, true, false));
    }

    @Test void theLastBladeThrowsItOnTheThirdHitByItself() {
        assertTrue(TrophyTuning.throwsCut(2, false, true));
        assertFalse(TrophyTuning.throwsCut(1, false, true));
        assertFalse(TrophyTuning.throwsCut(ComboState.CRITICAL, false, true));
    }

    @Test void anyOtherWeaponThrowsNothingWithoutTheEdge() {
        assertFalse(TrophyTuning.throwsCut(2, false, false));
        assertFalse(TrophyTuning.throwsCut(ComboState.CRITICAL, false, false));
    }
}
