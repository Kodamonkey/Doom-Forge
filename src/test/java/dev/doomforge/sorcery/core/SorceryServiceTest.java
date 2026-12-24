package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class SorceryServiceTest {
    static final SorceryTuning T = SorceryTuning.defaults();

    @Test void acceptedCastIsRecorded() {
        SorceryState s = SorceryState.full(T);
        assertTrue(SorceryService.cast(Spell.REPULSION, 0, s, EnumSet.noneOf(CastFlag.class), T).accepted());
        assertEquals(70f, s.essence(), 1e-4);
        assertEquals(120, s.cooldown(Spell.REPULSION));
    }

    @Test void rejectionChangesNothing() {
        SorceryState s = new SorceryState(10f, 0, new int[Spell.values().length], 0, Vec.ZERO);
        assertFalse(SorceryService.cast(Spell.REPULSION, 0, s, EnumSet.noneOf(CastFlag.class), T).accepted());
        assertEquals(10f, s.essence());
        assertEquals(0, s.cooldown(Spell.REPULSION));
        assertEquals(0, s.regenDelay());
    }
}
