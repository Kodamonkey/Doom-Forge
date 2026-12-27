package dev.doomforge.combat.core.twinblades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.twinblades.FormRun.Step;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FormRunTest {
    private static final long T = 1000;
    private final FormRun run = new FormRun();

    /** The ticks after the start on which each contact came, and the one on which it ended, last. */
    private List<Integer> play(Form form) {
        run.start(T, form, 7);
        List<Integer> at = new ArrayList<>();
        for (int i = 0; run.active(); i++) {
            for (Step step : run.tick(T + i)) {
                assertEquals(step.ended() ? FormRun.END : at.size(), step.contact());
                at.add(i);
            }
        }
        return at;
    }

    @Test
    void eachFormLandsAndEndsOnItsTicks() {
        assertEquals(List.of(5, 12), play(Form.WIND_BLADE));
        assertEquals(List.of(5, 14), play(Form.STEEL_CROSS));
        assertEquals(List.of(4, 10), play(Form.COUNTER_EDGE));
        assertEquals(List.of(4, 7, 10, 13, 16, 19, 22, 25, 28, 32, 40), play(Form.EDGE_STORM));
    }

    /** Its cuts come a tick later than on the player's own side; what is left of it is what they see. */
    @Test
    void oneTickBehindItIsOverWithTheirs() {
        FormRun theirs = new FormRun();
        theirs.start(T, Form.COUNTER_EDGE, 7);
        run.startBehind(T, Form.COUNTER_EDGE, 7);
        assertEquals(T + 1, run.startedAt());
        int ends = FormSpec.of(Form.COUNTER_EDGE).duration();
        for (int i = 0; i < ends; i++) {
            assertEquals(theirs.left(T + i), run.left(T + i));
            assertEquals(theirs.tick(T + i), run.tick(T + i + 1));
        }
        assertTrue(run.nearlyOver(T + ends, 0));
    }

    /** The news that one was thrown back may come during the next one. */
    @Test
    void theOneBeforeIsRemembered() {
        assertFalse(run.knows(0), "no press at all");
        run.start(T, Form.STEEL_CROSS, 7);
        assertTrue(run.knows(7));
        run.stop();
        run.start(T + 20, Form.WIND_BLADE, 9);
        assertTrue(run.knows(7) && run.knows(9));
        assertFalse(run.knows(8) || run.knows(0));
        assertEquals(T + 14, run.endOf(7));
        assertEquals(T + 32, run.endOf(9));
    }

    /** What takes its place may be heard of a little before its end, and by then every cut has landed. */
    @Test
    void givesWayOnlyNearItsEnd() {
        for (Form form : Form.values()) {
            FormSpec spec = FormSpec.of(form);
            run.start(T, form, 7);
            assertFalse(run.nearlyOver(T, 3));
            assertFalse(run.nearlyOver(T + spec.duration() - 4, 3));
            assertTrue(run.nearlyOver(T + spec.duration() - 3, 3));
            assertTrue(run.active(), "asking does not end it");
            assertTrue(spec.contacts().getLast().tick() < spec.duration() - 3, form + " has nothing left to land");
            run.stop();
            assertTrue(run.nearlyOver(T, 3), "there is none");
        }
    }

    @Test
    void ticksThatNeverCameLoseNoContact() {
        run.start(T, Form.EDGE_STORM, 7);
        assertEquals(List.of(0, 1, 2), run.tick(T + 11).stream().map(Step::contact).toList());
        assertEquals(List.of(), run.tick(T + 11));
        List<Step> rest = run.tick(T + 60);
        assertEquals(8, rest.size());
        assertTrue(rest.getLast().ended());
        assertFalse(run.active());
    }

    @Test
    void knowsWhatIsGoingOn() {
        assertFalse(run.active());
        assertNull(run.form());
        run.start(T, Form.STEEL_CROSS, 7);
        assertTrue(run.active());
        assertEquals(Form.STEEL_CROSS, run.form());
        assertEquals(7, run.seq());
        assertEquals(T, run.startedAt());
    }

    @Test
    void theStormIsCutBetweenOneBlowAndTheNext() {
        run.start(T, Form.EDGE_STORM, 7);
        assertTrue(run.canCut(T + 5));
        assertTrue(run.canCut(T + 6));
        assertFalse(run.canCut(T + 7));
        assertTrue(run.canCut(T + 8));
        assertEquals(T + 8, run.cutsFrom(T + 7), "what is asked for on a blow waits for it");
        assertEquals(T + 9, run.cutsFrom(T + 9));
        run.tick(T + 7);
        assertFalse(run.cut(T + 7));
        assertTrue(run.active());
        assertTrue(run.cut(T + 8));
        assertFalse(run.active());
        assertEquals(List.of(), run.tick(T + 10), "and no more blows come");
        assertFalse(run.cut(T + 11));
    }

    @Test
    void nothingCutsTheCounterWhileItCrosses() {
        run.start(T, Form.COUNTER_EDGE, 7);
        for (int i = 0; i <= 4; i++) {
            assertFalse(run.canCut(T + i), "tick " + i);
        }
        assertEquals(T + 5, run.cutsFrom(T));
        assertTrue(run.canCut(T + 5));
    }

    @Test
    void theCounterTakesNoDamageForFourTicks() {
        run.start(T, Form.COUNTER_EDGE, 7);
        assertTrue(run.untouchable(T));
        assertTrue(run.untouchable(T + 3));
        assertFalse(run.untouchable(T + 4));
        run.start(T, Form.EDGE_STORM, 8);
        assertFalse(run.untouchable(T), "nobody else has that");
    }

    /** What would cut it from outside, a spell, is held back up to its blow, that tick included. */
    @Test
    void knowsWhetherItIsStillCrossing() {
        assertFalse(run.crosses(T));
        run.start(T + 1, Form.COUNTER_EDGE, 7);
        assertTrue(run.crosses(T), "the server begins it one tick later");
        assertTrue(run.crosses(T + 1));
        assertTrue(run.crosses(T + 5));
        assertFalse(run.crosses(T + 6));
        run.stop();
        assertFalse(run.crosses(T + 2));
        run.start(T, Form.STEEL_CROSS, 8);
        assertFalse(run.crosses(T), "the others go through nobody");
    }

    @Test
    void aBlowThatStopsThePlayerStopsItAtAnyMoment() {
        run.start(T, Form.COUNTER_EDGE, 7);
        run.stop();
        assertFalse(run.active());
        assertFalse(run.untouchable(T + 1));
        assertEquals(List.of(), run.tick(T + 4));
    }

    /** The server hears of it a little out of step: what the player saw land lands, and nothing else. */
    @Test
    void whatThePlayerCutEndsHereWithWhatWasDue() {
        run.start(T, Form.EDGE_STORM, 7);
        run.tick(T + 6);
        assertEquals(List.of(1), run.cutShort(T + 6, 1, 2).stream().map(Step::contact).toList());
        assertFalse(run.active());
        assertEquals(List.of(), run.cutShort(T + 10, 1, 2), "only once");
        run.start(T, Form.COUNTER_EDGE, 8);
        run.tick(T + 2);
        assertEquals(List.of(0), run.cutShort(T + 2, 1, 2).stream().map(Step::contact).toList(), "nobody cuts the crossing before its blow");
    }

    /** Of a client that lies, or of news that came all at once: the blow of a crossing is not brought forward. */
    @Test
    void whatIsCutLongBeforeTheBlowOfItsCrossingLandsInItsTime() {
        run.start(T, Form.COUNTER_EDGE, 8);
        run.tick(T + 1);
        assertEquals(List.of(), run.cutShort(T + 1, 1, 2));
        assertFalse(run.active() || run.lands() || run.untouchable(T + 1), "the player is no longer in it");
        assertTrue(run.owes());
        assertEquals(List.of(), run.owed(T + 3));
        assertEquals(List.of(new Step(0)), run.owed(T + 4));
        assertTrue(run.lands() && run.bounces(), "it may be thrown back");
        assertEquals(6, run.left(T + 4));
        run.stop();
        assertEquals(List.of(), run.owed(T + 5), "only once");

        run.start(T + 20, Form.COUNTER_EDGE, 9);
        run.cutShort(T + 20, 1, 2);
        run.stop();
        assertFalse(run.owes(), "whoever is stopped then does not land it");
        assertEquals(List.of(), run.owed(T + 24));
    }

    /** One of those may be thrown back, and it is this form that was, with what was left of it when it was cut. */
    @Test
    void whatLandsWhenItIsCutIsStillOfIt() {
        run.startBehind(T, Form.COUNTER_EDGE, 8);
        run.cutShort(T + 4, 1, 2);
        assertFalse(run.active());
        assertTrue(run.lands() && run.bounces());
        assertEquals(8, run.seq());
        assertEquals(6, run.left(T + 4));
        run.stop();
        assertFalse(run.lands());
        assertEquals(0, run.left(T + 4));
        run.cutShort(T + 5, 1, 2);
        assertFalse(run.lands(), "there was none");
    }

    @Test
    void countsThoseThatHaveBegun() {
        assertEquals(0, run.begun());
        run.start(T, Form.STEEL_CROSS, 7);
        run.startBehind(T + 20, Form.COUNTER_EDGE, 7);
        run.stop();
        assertEquals(2, run.begun(), "whatever their numbers");
    }

    /** A raised guard throws back a whole blow, not each of the small cuts of a storm. */
    @Test
    void onlyItsLastCutBounces() {
        run.start(T, Form.EDGE_STORM, 7);
        run.tick(T + 28);
        assertFalse(run.bounces());
        run.tick(T + 32);
        assertTrue(run.bounces());
        run.start(T, Form.STEEL_CROSS, 8);
        run.tick(T + 5);
        assertTrue(run.bounces());
    }

    @Test
    void knowsWhatIsLeft() {
        run.start(T, Form.STEEL_CROSS, 7);
        assertEquals(14, run.left(T));
        assertEquals(4, run.left(T + 10));
        run.stop();
        assertEquals(0, run.left(T + 10));
    }

    @Test
    void anotherStartForgetsTheOneBefore() {
        run.start(T, Form.EDGE_STORM, 7);
        run.tick(T + 8);
        run.start(T + 9, Form.WIND_BLADE, 8);
        assertEquals(List.of(), run.tick(T + 13));
        assertEquals(List.of(new Step(0)), run.tick(T + 14));
    }
}
