package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class GuardMathTest {
    static final GuardTuning T = GuardTuning.defaults();

    @Test void coversSixtyDegreesToEachSide() {
        assertTrue(GuardMath.inFront(0, 0, 2, 120));
        assertTrue(GuardMath.inFront(0, Math.sin(Math.toRadians(59)), Math.cos(Math.toRadians(59)), 120));
        assertFalse(GuardMath.inFront(0, -Math.sin(Math.toRadians(61)), Math.cos(Math.toRadians(61)), 120));
        assertFalse(GuardMath.inFront(0, 0, -2, 120));
    }
    @Test void turnsWithThePlayer() {
        assertTrue(GuardMath.inFront(90, -2, 0, 120)); assertFalse(GuardMath.inFront(90, 2, 0, 120));
        assertTrue(GuardMath.inFront(-450, 2, 0, 120));
    }
    @Test void whoeverIsOnTopIsInFront() { assertTrue(GuardMath.inFront(0, 0, 0, 120)); }
    @Test void costsHalfTheDamageAndAtLeastOne() {
        assertEquals(2.25f, GuardMath.cost(4.5f, 0, T)); assertEquals(1f, GuardMath.cost(1f, 0, T));
    }
    @Test void aFirmGuardCostsThirtyPercentLess() { assertEquals(3.5f, GuardMath.cost(10f, 0.3f, T), 1e-5); }
    @Test void theDifficultyDoesNotCount() {
        for (float d : new float[] {1, 2, 3, 10}) {
            assertEquals(d, GuardMath.undoEasy(Math.min(d / 2 + 1, d)), 1e-5);
            assertEquals(d, GuardMath.undoHard(d * 3 / 2), 1e-5);
        }
    }
    @Test void aBlowMinecraftWouldIgnoreIsFree() {
        assertTrue(GuardMath.ignoredByVanilla(15, false, 3, 3));
        assertFalse(GuardMath.ignoredByVanilla(15, false, 4, 3), "a harder one goes through");
        assertFalse(GuardMath.ignoredByVanilla(10, false, 3, 3));
        assertFalse(GuardMath.ignoredByVanilla(15, true, 3, 3));
    }
    @Test void onlyBlowsByHandAreStopped() {
        assertTrue(new BlowFacts(true, false, false, false, false, false).parryable());
        assertFalse(new BlowFacts(false, false, false, false, false, false).guardable(), "a fall");
        assertFalse(new BlowFacts(true, true, false, false, false, false).guardable(), "a projectile");
        assertFalse(new BlowFacts(true, false, true, false, false, false).guardable(), "an explosion");
        assertFalse(new BlowFacts(true, false, false, true, false, false).guardable(), "magic");
        assertFalse(new BlowFacts(true, false, false, false, true, false).guardable(), "unblockable");
        var heavy = new BlowFacts(true, false, false, false, false, true);
        assertTrue(heavy.guardable()); assertFalse(heavy.parryable());
    }

    /** With the new core a guard that parried nothing is forgiven later, unless the settings say something else. */
    @Test void missedPressesAreForgivenLater() {
        assertEquals(40, T.withNewCore().missedPressTicks());
        assertEquals(T.parryTicks(), T.withNewCore().parryTicks());
        GuardTuning own = new GuardTuning(true, T.raiseTicks(), T.coneDegrees(), T.costShare(), T.minCost(), T.breakTicks(),
                T.parryTicks(), 30, T.parriedPressTicks(), T.staggerTicks(), T.bounceTicks(), T.cutTicks(), T.serverSlackTicks());
        assertEquals(own, own.withNewCore());
    }
}
