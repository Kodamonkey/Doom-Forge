package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class ArcaneEdgeTest {
    static final SorceryTuning T = SorceryTuning.defaults();
    static final EnumSet<CastFlag> NONE = EnumSet.noneOf(CastFlag.class);

    @Test void costsFortyAndRestsFifteenSecondsFromTheCast() {
        SorceryState s = SorceryState.full(T);
        assertTrue(SorceryService.cast(Spell.ARCANE_EDGE, 0, s, NONE, T).accepted());
        assertEquals(60f, s.essence(), 1e-4);
        assertEquals(300, s.cooldown(Spell.ARCANE_EDGE));
        assertEquals(CastReject.COOLDOWN, SorceryService.cast(Spell.ARCANE_EDGE, 0, s, NONE, T).reason());
    }

    @Test void lastsEightSeconds() {
        SorceryState s = SorceryState.full(T);
        assertFalse(s.edgeActive());
        s.lightEdge(T);
        for (int i = 0; i < 159; i++) s.tick(T);
        assertTrue(s.edgeActive());
        s.tick(T);
        assertFalse(s.edgeActive());
    }

    @Test void goesOutAtOnceWhenPutOut() {
        SorceryState s = SorceryState.full(T);
        s.lightEdge(T);
        s.putOutEdge();
        assertEquals(0, s.edgeTicks());
    }

    @Test void needsABlade() {
        assertEquals(CastReject.NO_WEAPON,
                CastRules.decide(Spell.ARCANE_EDGE, 0, SorceryState.full(T), EnumSet.of(CastFlag.NO_WEAPON), T).reason());
    }

    @Test void notKnowingItIsSaidBeforeHavingNoBlade() {
        assertEquals(CastReject.NOT_LEARNED, CastRules.decide(Spell.ARCANE_EDGE, 0, SorceryState.full(T),
                EnumSet.of(CastFlag.NO_WEAPON, CastFlag.NOT_LEARNED), T).reason());
    }

    @Test void badStoredTicksAreNone() {
        assertFalse(new SorceryState(1f, 0, null, 0, Vec.ZERO, false, -5).edgeActive());
    }

    @Test void essenceWonBackStopsAtTheMaximum() {
        SorceryState s = new SorceryState(96f, 0, null, 0, Vec.ZERO);
        s.addEssence(3, T);
        assertEquals(99f, s.essence(), 1e-4);
        s.addEssence(3, T);
        assertEquals(100f, s.essence(), 1e-4);
    }

    @Test void essenceAboveTheMaximumIsNotTakenByAGift() {
        SorceryState s = new SorceryState(110f, 0, null, 0, Vec.ZERO);
        s.addEssence(3, T);
        assertEquals(110f, s.essence(), 1e-4);
    }
}
