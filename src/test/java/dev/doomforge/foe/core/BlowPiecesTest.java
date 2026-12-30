package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.mobility.core.Stance;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What the saga adds to a blow, and what an enemy knows of whoever it fights. */
class BlowPiecesTest {
    private static final Blow CUT = Blow.of("cut", 14, 16, 2.4);

    private static BlowCue cue(BlowShape shape) { return BlowCue.of(CUT.shape(shape)); }

    @Test
    void theDrawingComesFromTheShape() {
        assertEquals(BlowCue.PLAIN, BlowCue.of(CUT));
        assertEquals(BlowCue.THRUST, cue(BlowShape.line(3, 0.9)));
        assertEquals(BlowCue.SWEEP_HIGH, cue(BlowShape.cone(3, 140).above(1.2)));
        assertEquals(BlowCue.SWEEP_LOW, cue(BlowShape.cone(3, 140).upTo(0.6)));
        assertEquals(BlowCue.RING, cue(BlowShape.around(3)));
        assertEquals(BlowCue.RING, cue(BlowShape.around(3).upTo(0.6)));
        assertEquals(BlowCue.SWEEP_HIGH, cue(BlowShape.around(4).above(1.2)));
        assertEquals(BlowCue.PLAIN, cue(BlowShape.none()));
        assertEquals(BlowCue.PLAIN, cue(BlowShape.contact(0.2)));
        assertEquals(BlowCue.PLAIN, cue(BlowShape.cone(3, 140).upTo(3)), "Nobody jumps over that.");
    }

    @Test
    void aFeintIsAWarningOfNothing() {
        Blow feint = Blow.feint("feint", 8);
        assertTrue(feint.isFeint());
        assertFalse(CUT.isFeint());
        assertEquals(8, feint.length());
        assertEquals(BlowCue.FEINT, BlowCue.of(feint));
        assertEquals(BlowShape.Kind.NONE, feint.shape().kind());
        assertFalse(feint.guardable() || feint.parryable() || feint.sweeping());
        assertEquals(0, feint.damage());
        assertEquals(0, feint.advance());
        assertEquals(BlowPower.NORMAL, feint.power());
    }

    @Test
    void theImpactsAreThoseOfTheRealBlows() {
        Attack attack = Attack.of(Blow.feint("feint", 8), Blow.feint("feint", 8), CUT, Blow.feint("feint", 8));
        assertEquals(30, attack.firstImpact());
        assertEquals(30, attack.lastImpact());
        assertEquals("cut", attack.opener().id());
        assertEquals("cut", Attack.of(CUT).opener().id());
        assertEquals("feint", Attack.of(Blow.feint("feint", 8)).opener().id());
        assertEquals(8, Attack.of(Blow.feint("feint", 8)).firstImpact());
    }

    /** The guard that comes for the feint is there for nothing, and the real one begins right after. */
    @Test
    void theRealOneFollowsAtOnce() {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(Attack.of(Blow.feint("feint", 8), CUT));
        for (int i = 1; i <= 8; i++) cycle.tick();
        assertTrue(cycle.blow().isFeint());
        assertEquals(StrikeCycle.Event.NEXT, cycle.tick());
        assertEquals("cut", cycle.blow().id());
        assertEquals(1, cycle.elapsed());
    }

    @Test
    void aFirmAttackIsNotCutByAParryUntilItsLastBlow() {
        Attack plain = Attack.of(CUT, CUT, CUT);
        Attack firm = plain.firmly();
        assertFalse(plain.firm());
        assertTrue(firm.firm());
        assertTrue(firm.harder(2).firm());
        assertEquals(List.of(true, true, false), List.of(firm.holds(0), firm.holds(1), firm.holds(2)));
        assertFalse(plain.holds(0));
        Attack hidden = Attack.of(CUT, CUT, Blow.feint("feint", 8)).firmly();
        assertFalse(hidden.holds(1), "What comes after it is nothing.");
    }

    @Test
    void whatEachRowIsFor() {
        Foe plain = Foe.PLAIN;
        for (Against against : Against.values()) assertEquals(against == Against.ANY, against.fits(plain), against.name());
        assertTrue(Against.HIGH.fits(new Foe(Stance.LEDGE, 2.4, false, 0, false, false)));
        assertFalse(Against.HIGH.fits(new Foe(Stance.NONE, 1.25, false, 0, false, false)), "Only a jump.");
        assertTrue(Against.BEHIND.fits(new Foe(Stance.NONE, 0, true, 0, false, false)));
        assertFalse(Against.STILL.fits(new Foe(Stance.NONE, 0, false, 19, false, false)));
        assertTrue(Against.STILL.fits(new Foe(Stance.NONE, 0, false, 20, false, false)));
        assertTrue(Against.GUARDING.fits(new Foe(Stance.NONE, 0, false, 0, true, false)));
        assertTrue(Against.CASTING.fits(new Foe(Stance.NONE, 0, false, 0, false, true)));
    }

    @Test
    void sizesAndHowFastTheyTurn() {
        assertEquals(FoeRank.COMMON, FoeRank.of(40, false));
        assertEquals(FoeRank.HARD, FoeRank.of(41, false));
        assertEquals(FoeRank.HARD, FoeRank.of(20, true));
        assertEquals(12, FoeRank.COMMON.turn());
        assertEquals(18, FoeRank.HARD.turn());
        assertEquals(30, FoeRank.GUARDIAN.turn());
    }

    @Test
    void oneInThreeAndNeverTheFirst() {
        Random random = new Random(3);
        OneInThree wide = new OneInThree(random::nextBoolean);
        Set<Integer> places = new HashSet<>();
        for (int round = 0; round < 60; round++) {
            List<Integer> chosen = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                boolean now = wide.next();
                assertEquals(now, wide.next(), "Asking changes nothing.");
                if (now) chosen.add(i);
                wide.made();
            }
            assertEquals(1, chosen.size());
            places.addAll(chosen);
        }
        assertEquals(Set.of(1, 2), places);
        wide.made();
        wide.forget();
        assertFalse(wide.next());
    }

    @Test
    void theyBackAwayFromWhoeverIsOutOfReach() {
        assertTrue(RingRule.cover(5).forward() < 0);
        assertEquals(RingRule.Step.STAY, RingRule.cover(RingRule.COVER));
        assertTrue(RingRule.COVERS_WITHIN > RingRule.COVER);
    }
}
