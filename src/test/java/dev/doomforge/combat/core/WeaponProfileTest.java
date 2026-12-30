package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class WeaponProfileTest {
    static final ComboTuning T = ComboTuning.defaults();
    static final ComboTuning HEAVY = WeaponProfile.defaults(WeaponKind.HEAVY).apply(T);
    static final ComboTuning LIGHT = WeaponProfile.defaults(WeaponKind.LIGHT).apply(T);

    /** Bread is of the same kind as a sword, for whoever only asks for the kind. */
    @Test void puttingTheWeaponAwayCutsAStrikeAsAnotherKindDoes() {
        for (WeaponKind kind : WeaponKind.values()) {
            assertFalse(kind.cutBy(kind, true));
            assertTrue(kind.cutBy(kind, false), "nothing to strike with: " + kind);
        }
        assertTrue(WeaponKind.NORMAL.cutBy(WeaponKind.HEAVY, true));
        assertTrue(WeaponKind.LIGHT.cutBy(WeaponKind.NORMAL, false));
    }

    @Test void normalWeaponsKeepTheCombo() {
        assertEquals(T, WeaponProfile.defaults(WeaponKind.NORMAL).apply(T));
    }

    @Test void heavyIsSlowerHarderLongerAndWider() {
        assertEquals(12, HEAVY.hit(0).durationTicks());
        assertEquals(18, HEAVY.hit(2).durationTicks());
        assertEquals(1.0, HEAVY.reachBonus(), 1e-9);
        assertTrue(HEAVY.arcDegrees() > T.arcDegrees());
        for (int i = 0; i < T.hitCount(); i++) {
            assertTrue(HEAVY.hit(i).impactTick() > T.hit(i).impactTick());
            assertTrue(HEAVY.hit(i).damageFraction() > T.hit(i).damageFraction());
            assertTrue(HEAVY.hit(i).knockback() > T.hit(i).knockback());
        }
    }

    @Test void lightIsFasterSofterShorterAndNarrower() {
        assertEquals(5, LIGHT.hit(0).durationTicks());
        assertEquals(2, LIGHT.hit(0).impactTick());
        assertTrue(LIGHT.reachBonus() < 0);
        assertTrue(LIGHT.arcDegrees() < T.arcDegrees());
        for (int i = 0; i < T.hitCount(); i++) {
            assertTrue(LIGHT.hit(i).durationTicks() < T.hit(i).durationTicks());
            assertTrue(LIGHT.hit(i).damageFraction() < T.hit(i).damageFraction());
            assertTrue(LIGHT.hit(i).knockback() < T.hit(i).knockback());
        }
    }

    @ParameterizedTest @EnumSource(WeaponKind.class)
    void theRestOfTheTuningStays(WeaponKind kind) {
        ComboTuning t = WeaponProfile.defaults(kind).apply(T.withEnabled(false));
        assertFalse(t.enabled());
        assertEquals(T.hitCount(), t.hitCount());
        assertEquals(T.chainWindowTicks(), t.chainWindowTicks());
        assertEquals(T.serverSlackTicks(), t.serverSlackTicks());
        assertEquals(T.secondaryFraction(), t.secondaryFraction());
    }

    @Test void anArcNeverPassesAFullTurn() {
        assertEquals(360.0, new WeaponProfile(1, 1, 1, 0, 9).apply(T).arcDegrees());
    }

    @Test void anExtremeProfileStillLandsBeforeItEnds() {
        for (HitSpec h : new WeaponProfile(0.01, 1, 1, 0, 1).apply(T).hits()) {
            assertTrue(h.durationTicks() >= 1 && h.impactTick() < h.durationTicks());
        }
    }
}
