package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class SorceryStateTest {
    static final SorceryTuning T = SorceryTuning.defaults();

    @Test void fullStartsAtMax() { assertEquals(100f, SorceryState.full(T).essence()); }

    @Test void recordChargesAndStartsCooldown() {
        SorceryState s = SorceryState.full(T);
        s.record(Spell.BOLT, 15f, T);
        assertEquals(85f, s.essence(), 1e-4);
        assertEquals(30, s.regenDelay());
        assertEquals(10, s.cooldown(Spell.BOLT));
        assertEquals(0, s.cooldown(Spell.AEGIS));
    }

    @Test void regenWaitsForDelayThenAddsPerTick() {
        SorceryState s = SorceryState.full(T);
        s.record(Spell.BOLT, 15f, T);
        for (int i = 0; i < 30; i++) s.tick(T);
        assertEquals(85f, s.essence(), 1e-4);
        assertEquals(0, s.cooldown(Spell.BOLT));
        s.tick(T);
        assertEquals(85.2f, s.essence(), 1e-4);
    }

    @Test void regenStopsAtMax() {
        SorceryState s = new SorceryState(99.9f, 0, new int[Spell.values().length], 0, Vec.ZERO);
        s.tick(T);
        assertEquals(100f, s.essence(), 1e-4);
    }

    @Test void recordNeverGoesNegative() {
        SorceryState s = new SorceryState(10f, 0, new int[Spell.values().length], 0, Vec.ZERO);
        s.record(Spell.REPULSION, 30f, T);
        assertEquals(0f, s.essence());
    }

    @Test void aegisLastsItsTicks() {
        SorceryState s = SorceryState.full(T);
        s.startAegis(new Vec(0, 0, 2), T);
        assertTrue(s.aegisActive());
        assertEquals(new Vec(0, 0, 1), s.aegisFacing());
        for (int i = 0; i < 20; i++) s.tick(T);
        assertFalse(s.aegisActive());
    }

    @Test void constructorSanitizes() {
        SorceryState s = new SorceryState(Float.NaN, -3, new int[] {5, -2}, -1, new Vec(Double.NaN, 0, 0));
        assertEquals(0f, s.essence());
        assertEquals(0, s.regenDelay());
        assertArrayEquals(Arrays.copyOf(new int[] {5}, Spell.values().length), s.cooldownsCopy());
        assertEquals(0, s.aegisTicks());
        assertEquals(Vec.ZERO, s.aegisFacing());
        assertEquals(Spell.values().length, new SorceryState(1f, 0, new int[] {1, 2, 3, 4, 5, 6, 7, 8}, 0, Vec.ZERO).cooldownsCopy().length);
    }

    @Test void clampToLowersEssence() {
        SorceryState s = SorceryState.full(T);
        s.clampTo(T.withMaxEssence(50f));
        assertEquals(50f, s.essence());
    }

    @Test void castCountCountsRecords() {
        SorceryState s = SorceryState.full(T);
        assertEquals(0, s.castCount());
        s.record(Spell.BOLT, 15f, T); s.record(Spell.AEGIS, 25f, T);
        assertEquals(2, s.castCount());
    }

    @Test void farnessDrinksEssenceInsteadOfGainingIt() {
        SorceryState s = SorceryState.full(T);
        s.record(Spell.FARNESS, 5f, T);
        s.raiseFarness();
        assertTrue(s.farnessUp());
        for (int i = 0; i < 40; i++) s.tick(T);
        assertEquals(95f - 24f, s.essence(), 1e-3);
        assertTrue(s.farnessUp());
    }

    @Test void farnessDropsByItselfWhenEssenceRunsOut() {
        SorceryState s = new SorceryState(6f, 0, null, 0, Vec.ZERO, true);
        for (int i = 0; i < 9; i++) s.tick(T);
        assertTrue(s.farnessUp());
        s.tick(T);
        assertFalse(s.farnessUp());
        assertEquals(0f, s.essence());
        assertEquals(20, s.cooldown(Spell.FARNESS));
        s.tick(T);
        assertEquals(0f, s.essence());
    }

    @Test void droppingFarnessStartsItsCooldownAndTheRegenPause() {
        SorceryState s = new SorceryState(50f, 0, null, 0, Vec.ZERO, true);
        s.dropFarness(T);
        assertFalse(s.farnessUp());
        assertEquals(20, s.cooldown(Spell.FARNESS));
        for (int i = 0; i < 30; i++) s.tick(T);
        assertEquals(50f, s.essence(), 1e-4);
        s.tick(T);
        assertEquals(50.2f, s.essence(), 1e-4);
    }

    @Test void droppingWhatIsNotUpChangesNothing() {
        SorceryState s = SorceryState.full(T);
        s.dropFarness(T);
        assertEquals(0, s.cooldown(Spell.FARNESS));
        assertEquals(0, s.regenDelay());
    }

    @Test void equipmentRaisesTheMaximumAndTheRegen() {
        SorceryTuning better = T.withMaxEssence(140).withRegenPerSecond(5);
        SorceryState s = SorceryState.full(T);
        s.tick(better);
        assertEquals(100.25f, s.essence(), 1e-4);
        for (int i = 0; i < 200; i++) s.tick(better);
        assertEquals(140f, s.essence(), 1e-4);
        s.clampTo(T);
        assertEquals(100f, s.essence(), 1e-4);
    }
}
