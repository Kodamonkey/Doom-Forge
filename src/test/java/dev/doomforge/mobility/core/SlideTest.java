package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.Flag.*;
import static dev.doomforge.mobility.core.MobilityMove.*;
import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SlideTest {
    private static Decision ask(MobilityMove move, MobilityState state, long time, Side side) {
        return MobilityRules.decide(move, state, facts(15f, time, GROUNDED), T, side);
    }

    @Test void itTravelsAtTheEndOfTheList() {
        assertEquals(6, SLIDE.ordinal());
    }
    @Test void everybodySlidesOnTheGroundAndNobodyInTheAir() {
        for (Side side : Side.values()) {
            Decision d = MobilityRules.decide(SLIDE, new MobilityState(), knowing(facts(15f, 100, GROUNDED)), T, side);
            assertTrue(d.accepted());
            assertEquals(1.5f, d.staminaCost());
        }
        assertFalse(MobilityRules.decide(SLIDE, airborne(5), facts(15f, 100), T, Side.SERVER).accepted());
        assertEquals(RejectReason.NO_STAMINA,
                MobilityRules.decide(SLIDE, new MobilityState(), facts(1.4f, 100, GROUNDED), T, Side.SERVER).reason());
    }
    @Test void tenTicksFromOneToTheNextAndToARoll() {
        for (MobilityMove first : new MobilityMove[] {SLIDE, ROLL}) {
            MobilityState s = new MobilityState();
            s.record(first, 100, T, true);
            MobilityMove second = first == SLIDE ? ROLL : SLIDE;
            for (MobilityMove next : new MobilityMove[] {first, second}) {
                assertEquals(RejectReason.TOO_SOON, ask(next, s, 109, Side.CLIENT).reason());
                assertTrue(ask(next, s, 110, Side.CLIENT).accepted());
                assertTrue(ask(next, s, 108, Side.SERVER).accepted());
            }
        }
    }
    @Test void aDashComesOutOfItAtOnceAndItWaitsForOne() {
        MobilityState s = new MobilityState();
        s.record(SLIDE, 100, T, true);
        assertTrue(ask(DASH, s, 100, Side.CLIENT).accepted());
        s = new MobilityState();
        s.record(DASH, 100, T, true);
        assertEquals(RejectReason.TOO_SOON, ask(SLIDE, s, 105, Side.CLIENT).reason());
        assertTrue(ask(SLIDE, s, 106, Side.CLIENT).accepted());
    }
    @Test void itProtectsFromNothing() {
        MobilityState s = new MobilityState();
        s.record(SLIDE, 100, T, true);
        assertFalse(s.invulnerableAt(101));
        assertEquals(0, s.airDashesUsed());
    }

    /** In a plunge only a dash is let through, if there is one left; the caller says whether it is locked otherwise. */
    @Test void onlyADashComesOutOfAPlunge() {
        MobilityState s = airborne(5);
        s.record(PLUNGE, 100, T, false);
        s.startPlunge(80, 0);
        s.rested();
        assertTrue(MobilityRules.decide(DASH, s, facts(15f, 100), T, Side.CLIENT).accepted());
        for (MobilityMove other : new MobilityMove[] {DOUBLE_JUMP, WALL_JUMP, GLIDE, PLUNGE, ROLL, SLIDE}) {
            assertEquals(RejectReason.LOCKED, MobilityRules.decide(other, s, facts(15f, 120), T, Side.SERVER).reason(), other.name());
        }
        s.record(DASH, 101, T, false);
        assertFalse(s.plunging());
        s.startPlunge(70, 0);
        assertEquals(RejectReason.NO_CHARGES, MobilityRules.decide(DASH, s, facts(15f, 120), T, Side.CLIENT).reason());
    }
}
