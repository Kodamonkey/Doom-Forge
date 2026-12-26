package dev.doomforge.bestiary.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import org.junit.jupiter.api.Test;

class SlagShieldTest {
    @Test
    void fromTheFrontCommonBlowsBounce() {
        for (BlowKind kind : new BlowKind[] {BlowKind.COMBO, BlowKind.BOLT, BlowKind.CHARGED_BOLT, BlowKind.REPULSION,
                BlowKind.ARCANE_CUT, BlowKind.FORM, BlowKind.SECOND_EDGE}) {
            assertEquals(BlowResult.BLOCKED, SlagShield.answer(kind, 0, false), kind.name());
            assertEquals(BlowResult.BLOCKED, SlagShield.answer(kind, 75, false), kind.name());
        }
    }

    @Test
    void whatOpensIt() {
        assertEquals(BlowResult.LANDS, SlagShield.answer(BlowKind.CRITICAL, 0, false));
        assertEquals(BlowResult.LANDS, SlagShield.answer(BlowKind.PLUNGE, 0, false));
        assertEquals(BlowResult.LANDS, SlagShield.answer(BlowKind.CONVERGENCE, 0, false));
        assertEquals(BlowResult.LANDS, SlagShield.answer(BlowKind.COMBO, 0, true), "after its own blow");
        assertEquals(BlowResult.LANDS, SlagShield.answer(BlowKind.COMBO, 100, false), "from behind");
    }

    @Test
    void onlyAPlungeBreaksIt() {
        for (BlowKind kind : BlowKind.values()) {
            assertEquals(kind == BlowKind.PLUNGE, SlagShield.breaks(kind));
        }
    }

    @Test
    void anglesAreMeasuredAsMinecraftDoes() {
        assertEquals(0, SlagShield.angle(0, 0, 3), 1e-6, "0 looks south");
        assertEquals(180, SlagShield.angle(0, 0, -3), 1e-6);
        assertEquals(90, SlagShield.angle(0, 2, 0), 1e-6);
        assertEquals(0, SlagShield.angle(-90, 2, 0), 1e-6, "-90 looks east");
        assertEquals(10, SlagShield.angle(355, -Math.sin(Math.toRadians(5)), Math.cos(Math.toRadians(5))), 1e-6);
        assertEquals(0, SlagShield.angle(720, 0, 1), 1e-6);
    }
}
