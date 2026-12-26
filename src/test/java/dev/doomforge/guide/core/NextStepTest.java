package dev.doomforge.guide.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.path.core.Road;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import org.junit.jupiter.api.Test;

class NextStepTest {
    private static NextStep now(ProgressState state, boolean lit, boolean finished, boolean ruins) {
        return NextStep.of(Road.next(state, lit, finished).goal(), ruins, true);
    }

    /** From the first minute to what is left after the ending, with the rule of the guide ember. */
    @Test
    void followsTheRoadFromTheFirstMinuteToAfterTheEnding() {
        ProgressState state = new ProgressState();
        assertEquals(NextStep.FORGE, now(state, false, false, true));
        state.award(EmberSource.FORGE);
        assertEquals(NextStep.GUARDIAN, now(state, true, false, true));
        state.grant(Seal.OREN);
        assertEquals(NextStep.GUARDIAN, now(state, true, false, true));
        state.grant(Seal.YSRA);
        state.grant(Seal.GORM);
        assertEquals(NextStep.DOOR, now(state, true, false, true));
        assertEquals(NextStep.FORGE, now(state, false, false, true), "no forge of theirs burns: no way down");
        assertEquals(NextStep.HEART, now(state, true, true, true));
        for (int i = 0; i < EmberSource.HEART.times(); i++) {
            state.award(EmberSource.HEART);
        }
        assertEquals(NextStep.ECHO, now(state, true, true, true));
    }

    @Test
    void sendsNobodyToLookForRuinsThatAreNotThere() {
        ProgressState state = new ProgressState();
        assertEquals(NextStep.NO_RUINS, now(state, false, false, false));
        assertEquals(NextStep.NO_RUINS, now(state, true, false, false));
        for (Seal seal : Seal.values()) {
            state.grant(seal);
        }
        assertEquals(NextStep.DOOR, now(state, true, false, false));
        assertEquals(NextStep.ECHO, now(state, true, true, false), "the hearts are ruins too");
    }

    /** Without fog there are no hearts, and the guide ember goes on to the way down. */
    @Test
    void sendsNobodyToLookForHeartsWhereThereIsNoMurk() {
        assertEquals(NextStep.ECHO, NextStep.of(Road.Goal.HEART, true, false));
        assertEquals(NextStep.HEART, NextStep.of(Road.Goal.HEART, true, true));
        for (Road.Goal goal : Road.Goal.values()) {
            if (goal != Road.Goal.HEART) {
                assertEquals(NextStep.of(goal, true, true), NextStep.of(goal, true, false), goal.name());
            }
        }
    }
}
