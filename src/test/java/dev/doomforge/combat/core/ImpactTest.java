package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** How much a blow that lands is felt. */
class ImpactTest {
    private final CameraPush push = new CameraPush();

    @Test void eachBlowOfTheComboHasItsOwnWeight() {
        assertEquals(ImpactKind.LIGHT, ImpactKind.of(WeaponKind.LIGHT, 2));
        assertEquals(ImpactKind.CUT, ImpactKind.of(WeaponKind.NORMAL, 0));
        assertEquals(ImpactKind.CUT, ImpactKind.of(WeaponKind.NORMAL, 1));
        assertEquals(ImpactKind.FINISHER, ImpactKind.of(WeaponKind.NORMAL, 2));
        assertEquals(ImpactKind.HEAVY, ImpactKind.of(WeaponKind.HEAVY, 0));
        for (WeaponKind weapon : WeaponKind.values()) {
            assertEquals(ImpactKind.CRITICAL, ImpactKind.of(weapon, ComboState.CRITICAL));
        }
    }

    @ParameterizedTest @EnumSource
    void whoeverIsHitStopsAtLeastAsLongAsWhoeverHits(ImpactKind kind) {
        assertTrue(kind.striker() > 0 && kind.struck() >= kind.striker());
    }

    @Test void theViewNodsToTheSideOfTheBlowForThreeTicks() {
        push.add(100, 0.8f, -1, 1);
        assertEquals(0.8f, push.pitch(100), 1e-4f);
        assertTrue(push.roll(100) < 0);
        assertTrue(push.pitch(101) < 0.8f && push.pitch(101) > push.pitch(102));
        assertEquals(0, push.pitch(103));
        assertEquals(0, push.roll(103), 1e-6f);
        assertEquals(0, push.pitch(99.5), "not before it lands");
    }

    @Test void aParryPushesTheViewBack() {
        push.add(100, ImpactKind.PARRY.degrees(), 0, 1);
        assertEquals(-0.6f, push.pitch(100), 1e-4f);
        assertEquals(0, push.roll(100), 1e-6f);
    }

    @Test void theStrengthIsUpToThePlayer() {
        push.add(100, 1.5f, 1, 0.5f);
        assertEquals(0.75f, push.pitch(100), 1e-4f);
        push.add(200, 1.5f, 1, 0);
        assertEquals(0, push.pitch(200));
    }

    @Test void blowsAddUpToALimit() {
        for (int i = 0; i < 12; i++) {
            push.add(100 + i * 0.1, 1.5f, 1, 1);
            assertTrue(push.pitch(100 + i * 0.1) <= CameraPush.MAX_PITCH && push.roll(100 + i * 0.1) <= CameraPush.MAX_ROLL);
        }
        assertEquals(CameraPush.MAX_PITCH, push.pitch(101.1), 1e-4f);
    }

    @Test void oneBlowThatTouchesFivePushesOnce() {
        for (int i = 0; i < 5; i++) {
            push.add(100, 0.3f, 1, 1);
        }
        assertEquals(0.3f, push.pitch(100), 1e-4f);
    }

    @Test void theBladeIsHeardATickBeforeItLands() {
        assertEquals(2, new HitSpec(3, 8, 1, 1).whistleTick());
        assertEquals(0, new HitSpec(0, 8, 1, 1).whistleTick());
    }
}
