package dev.doomforge.mobility.core;

import static dev.doomforge.mobility.core.TestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.CutMatrix.Doing;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class StanceRulesTest {
    private static double blocks(Stance stance) {
        return StanceRules.of(stance).speeds().stream().mapToDouble(d -> d).sum();
    }

    /** Section 7 of nucleo.md. */
    @ParameterizedTest
    @CsvSource({"ROLL,6,2.7,4,false,1.5,true,10,ROLL", "SLIDE,14,4.4,13,true,1.5,false,10,SLIDE"})
    void theTableOfTheDesign(Stance stance, int ticks, double blocks, int low, boolean gaps, float cost, boolean tires, int wait,
            Doing doing) {
        StanceRules rules = StanceRules.of(stance);
        assertEquals(ticks, rules.ticks());
        assertEquals(blocks, blocks(stance), 0.05);
        assertEquals(low, rules.lowTicks());
        assertEquals(gaps, rules.fitsGaps());
        assertEquals(cost, rules.cost());
        assertEquals(tires, rules.tires());
        assertEquals(wait, rules.waitTicks());
        assertEquals(doing, rules.doing());
    }
    @Test void aSlideOnlySlowsDown() {
        List<Double> speeds = StanceRules.of(Stance.SLIDE).speeds();
        assertEquals(0.42, speeds.getFirst());
        assertEquals(0.22, speeds.getLast());
        for (int i = 1; i < speeds.size(); i++) assertTrue(speeds.get(i) <= speeds.get(i - 1), "tick " + i);
    }
    @Test void thePlungeHasItsTwoRows() {
        assertEquals(Doing.PLUNGE_FALL, StanceRules.of(Stance.PLUNGE).doing());
        assertEquals(StanceRules.ENDLESS, StanceRules.of(Stance.PLUNGE).ticks());
        assertEquals(Doing.PLUNGE_LANDING, StanceRules.of(Stance.PLUNGE_LANDING).doing());
        assertEquals(0, StanceRules.of(Stance.PLUNGE).lowTicks());
    }
    /** So that a new one is a new row and nothing else has to know. */
    @ParameterizedTest @EnumSource(Stance.class)
    void everyStanceHasARow(Stance stance) {
        assertNotNull(StanceRules.of(stance));
    }
    @Test void standingHoldsNothingAndNothingEndsIt() {
        assertEquals(Doing.FREE, StanceRules.of(Stance.NONE).doing());
        assertFalse(StanceRules.of(Stance.NONE).endedBy(facts(15f, 0, Flag.IN_FLUID, Flag.MOVEMENT_LOCKED), 9));
    }

    @ParameterizedTest @EnumSource(value = Stance.class, names = {"ROLL", "SLIDE"})
    void waterAndWhateverLocksThePlayerEndIt(Stance stance) {
        StanceRules rules = StanceRules.of(stance);
        assertFalse(rules.endedBy(facts(15f, 0, Flag.GROUNDED), 0));
        assertTrue(rules.endedBy(facts(15f, 0, Flag.GROUNDED, Flag.IN_FLUID), 0));
        assertTrue(rules.endedBy(facts(15f, 0, Flag.GROUNDED, Flag.MOVEMENT_LOCKED), 0));
    }
    @Test void aSlideEndsInTheAirAndNotOnAStep() {
        assertFalse(StanceRules.of(Stance.SLIDE).endedBy(facts(15f, 0), 2));
        assertTrue(StanceRules.of(Stance.SLIDE).endedBy(facts(15f, 0), 3));
        assertFalse(StanceRules.of(Stance.ROLL).endedBy(facts(15f, 0), 3));
    }
    @Test void onlyTheSlideEndsOnAHit() {
        assertTrue(StanceRules.of(Stance.SLIDE).endsOnHit());
        assertFalse(StanceRules.of(Stance.ROLL).endsOnHit());
    }

    @Test void eachMoveOfTheFeetNamesItsStance() {
        assertEquals(Stance.ROLL, MobilityMove.ROLL.stance());
        assertEquals(Stance.SLIDE, MobilityMove.SLIDE.stance());
        assertEquals(Stance.PLUNGE, MobilityMove.PLUNGE.stance());
        assertEquals(Stance.NONE, MobilityMove.DASH.stance());
    }
}
