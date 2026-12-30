package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class BoltMathTest {
    static final SorceryTuning T = SorceryTuning.defaults();

    @Test void costAndDamageScaleWithCharge() {
        assertEquals(15f, BoltMath.cost(0, T), 1e-4);
        assertEquals(25f, BoltMath.cost(10, T), 1e-4);
        assertEquals(35f, BoltMath.cost(20, T), 1e-4);
        assertEquals(35f, BoltMath.cost(30, T), 1e-4);
        assertEquals(5f, BoltMath.damage(0, T), 1e-4);
        assertEquals(8.5f, BoltMath.damage(10, T), 1e-4);
        assertEquals(12f, BoltMath.damage(20, T), 1e-4);
    }

    @Test void effectiveChargeClampsGarbage() {
        assertEquals(12, BoltMath.effectiveCharge(20, 100L, 110L, T));   // 10 real ticks + 2 slack
        assertEquals(0, BoltMath.effectiveCharge(20, -1L, 110L, T));     // never started charging
        assertEquals(0, BoltMath.effectiveCharge(-5, 100L, 110L, T));
        assertEquals(20, BoltMath.effectiveCharge(1000, 0L, 1000L, T));
    }

    @Test void maxAffordableChargeStopsAtTheEssenceOnHand() {
        assertEquals(20, BoltMath.maxAffordableCharge(100f, T));  // full essence: full charge
        assertEquals(10, BoltMath.maxAffordableCharge(25f, T));   // cost(10) = 25, cost(11) = 26
        assertEquals(0, BoltMath.maxAffordableCharge(15f, T));    // only the uncharged bolt
        assertEquals(-1, BoltMath.maxAffordableCharge(14f, T));   // not even an uncharged bolt
    }

    @Test void maxAffordableChargeWithNoChargeTime() {
        // boltChargeTicks 0: the only charge is 0, and it already costs the full price (fraction 1).
        SorceryTuning instant = withChargeTicks(0);
        assertEquals(0, BoltMath.maxAffordableCharge(35f, instant));
        assertEquals(-1, BoltMath.maxAffordableCharge(34f, instant));
        assertEquals(0, BoltMath.maxAffordableCharge(100f, withChargeTicks(-3)));
    }

    @Test void lifetimeCoversTheRangePlusASecond() {
        assertEquals(36, BoltMath.lifetimeTicks(40, 2.5));   // ceil(16) + 20
        assertEquals(37, BoltMath.lifetimeTicks(41, 2.5));   // ceil(16.4) + 20
        assertEquals(420, BoltMath.lifetimeTicks(40, 0.1));
        assertEquals(20, BoltMath.lifetimeTicks(0, 2.5));
    }

    @Test void lifetimeIsFiniteForBadNumbers() {
        assertEquals(420, BoltMath.lifetimeTicks(40, 0));                     // slowest speed the config allows
        assertEquals(420, BoltMath.lifetimeTicks(40, Double.NaN));
        assertEquals(20, BoltMath.lifetimeTicks(Double.NaN, 2.5));
        assertEquals(20, BoltMath.lifetimeTicks(-5, 2.5));
        assertTrue(BoltMath.lifetimeTicks(Double.POSITIVE_INFINITY, 2.5) > 0);
    }

    /** Whoever cast it is not told that an aegis has sent it back: only the way it flies says so. */
    @Test void aBoltThatComesBackIsNotOneThatLeaves() {
        Vec eyes = new Vec(0, 1.62, 0), hand = new Vec(-0.15, 1.47, 0.5), way = new Vec(0, 0, 2.5);
        assertTrue(BoltMath.leaves(eyes, hand, way));
        assertTrue(BoltMath.leaves(eyes, hand.plus(way.scale(4)), way));
        for (int tick = 0; tick < 4; tick++) {
            assertFalse(BoltMath.leaves(eyes, hand.plus(way.scale(4 - tick)), way.scale(-1)), "back, " + tick);
        }
    }

    @Test void holdingPastThreeSecondsCancels() {
        assertFalse(BoltMath.cancelled(60, T));
        assertTrue(BoltMath.cancelled(61, T));
    }

    private static SorceryTuning withChargeTicks(int ticks) {
        return new SorceryTuning(T.enabled(), T.maxEssence(), T.regenPerSecond(), T.regenDelayTicks(),
                T.boltMinCost(), T.boltMaxCost(), T.boltMinDamage(), T.boltMaxDamage(), ticks,
                T.boltCancelTicks(), T.boltCooldownTicks(), T.boltSpeed(), T.boltRange(), T.aegisCost(),
                T.aegisTicks(), T.aegisCooldownTicks(), T.aegisConeDegrees(), T.repulsionCost(),
                T.repulsionCooldownTicks(), T.repulsionRadius(), T.repulsionHorizontal(), T.repulsionVertical(),
                T.repulsionDamage(), T.aimToleranceDegrees(), T.chargeSlackTicks(),
                T.farness(), T.convergence(), T.edge());
    }
}
