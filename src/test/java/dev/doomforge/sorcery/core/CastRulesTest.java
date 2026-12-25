package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class CastRulesTest {
    static final SorceryTuning T = SorceryTuning.defaults();

    @Test void checksInOrder() {
        SorceryState s = SorceryState.full(T);
        assertEquals(CastReject.DISABLED, CastRules.decide(Spell.BOLT, 0, s, EnumSet.of(CastFlag.BAD_STATE), T.withEnabled(false)).reason());
        assertEquals(CastReject.BAD_STATE, CastRules.decide(Spell.BOLT, 0, s, EnumSet.of(CastFlag.BAD_STATE, CastFlag.LOCKED), T).reason());
        assertEquals(CastReject.BUSY, CastRules.decide(Spell.BOLT, 0, s, EnumSet.of(CastFlag.LOCKED), T).reason());
        assertEquals(CastReject.BUSY, CastRules.decide(Spell.AEGIS, 0, s, EnumSet.of(CastFlag.USING_ITEM), T).reason());
    }

    @Test void rejectsOnCooldown() {
        SorceryState s = SorceryState.full(T);
        s.record(Spell.AEGIS, 25f, T);
        assertEquals(CastReject.COOLDOWN, CastRules.decide(Spell.AEGIS, 0, s, EnumSet.noneOf(CastFlag.class), T).reason());
        assertTrue(CastRules.decide(Spell.BOLT, 0, s, EnumSet.noneOf(CastFlag.class), T).accepted());
    }

    @Test void essenceEqualToCostIsEnough() {
        SorceryState low = new SorceryState(14f, 0, new int[Spell.values().length], 0, Vec.ZERO);
        assertEquals(CastReject.NO_ESSENCE, CastRules.decide(Spell.BOLT, 0, low, EnumSet.noneOf(CastFlag.class), T).reason());
        SorceryState exact = new SorceryState(15f, 0, new int[Spell.values().length], 0, Vec.ZERO);
        CastDecision d = CastRules.decide(Spell.BOLT, 0, exact, EnumSet.noneOf(CastFlag.class), T);
        assertTrue(d.accepted());
        assertEquals(15f, d.cost(), 1e-4);
    }

    @Test void convergenceNeedsBothLightsFused() {
        SorceryState s = SorceryState.full(T);
        EnumSet<CastFlag> none = EnumSet.noneOf(CastFlag.class);
        assertEquals(CastReject.NOT_CHARGED, SorceryService.cast(Spell.CONVERGENCE, 19, s, none, T).reason());
        assertEquals(100f, s.essence());
        assertTrue(SorceryService.cast(Spell.CONVERGENCE, 20, s, none, T).accepted());
        assertEquals(20f, s.essence(), 1e-4);
        assertEquals(400, s.cooldown(Spell.CONVERGENCE));
    }

    @Test void convergenceMayStartWithNoChargeButNotWithoutEssence() {
        EnumSet<CastFlag> none = EnumSet.noneOf(CastFlag.class);
        assertTrue(CastRules.mayStart(Spell.CONVERGENCE, SorceryState.full(T), none, T).accepted());
        SorceryState low = new SorceryState(79f, 0, null, 0, Vec.ZERO);
        assertEquals(CastReject.NO_ESSENCE, CastRules.mayStart(Spell.CONVERGENCE, low, none, T).reason());
    }

    @Test void nothingIsCastFromInsideFarness() {
        SorceryState up = new SorceryState(100f, 0, null, 0, Vec.ZERO, true);
        for (Spell spell : Spell.values()) {
            assertEquals(CastReject.BUSY, CastRules.decide(spell, 40, up, EnumSet.noneOf(CastFlag.class), T).reason(),
                    spell.name());
            assertFalse(CastRules.mayStart(spell, up, EnumSet.noneOf(CastFlag.class), T).accepted(), spell.name());
        }
    }

    @Test void nothingIsCastBeforeLearningIt() {
        EnumSet<CastFlag> flags = EnumSet.of(CastFlag.NOT_LEARNED);
        for (Spell spell : Spell.values()) {
            assertEquals(CastReject.NOT_LEARNED, CastRules.decide(spell, 40, SorceryState.full(T), flags, T).reason(),
                    spell.name());
            assertEquals(CastReject.NOT_LEARNED, CastRules.mayStart(spell, SorceryState.full(T), flags, T).reason(),
                    spell.name());
        }
    }

    @Test void notKnowingASpellIsToldBeforeItsCooldownOrItsPrice() {
        SorceryState spent = new SorceryState(0f, 0, new int[] {9, 9, 9, 9, 9}, 0, Vec.ZERO);
        assertEquals(CastReject.NOT_LEARNED,
                CastRules.decide(Spell.BOLT, 0, spent, EnumSet.of(CastFlag.NOT_LEARNED), T).reason());
    }
}
