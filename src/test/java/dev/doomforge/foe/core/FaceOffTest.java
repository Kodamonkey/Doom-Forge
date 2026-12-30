package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.FaceOff.Facts;
import dev.doomforge.foe.core.FaceOff.State;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FaceOffTest {
    private static final Blow BLOW = Blow.of("true", FaceOff.WARNING, 16, 2.6).power(BlowPower.STRONG);

    private FaceOff face = new FaceOff();

    /** Still, with the guard up, seen and with nobody else striking. */
    private static Facts still(double distance) { return new Facts(distance, true, true, true, true, false, false); }

    private static Facts moving(double distance) { return new Facts(distance, true, true, false, true, false, false); }

    private static Facts striking(double distance, boolean still) { return new Facts(distance, true, true, still, true, true, false); }

    private void look(int ticks, Facts facts) {
        for (int i = 0; i < ticks; i++) face.tick(facts);
    }

    private void begin() {
        look(FaceOff.ACCEPTED, still(6));
        assertEquals(State.WALKING, face.state());
    }

    private void strike() {
        begin();
        face.tick(still(FaceOff.STRIKES_FROM));
        assertEquals(State.STRIKING, face.state());
    }

    @Test
    void twentyTicksAndNotNineteen() {
        look(19, still(6));
        assertEquals(State.LOOKING, face.state());
        face.tick(moving(6));
        assertEquals(State.NONE, face.state());
        look(19, still(6));
        assertEquals(State.LOOKING, face.state());
        assertEquals(State.WALKING, face.tick(still(6)));
    }

    @Test
    void fromFourToEightBlocks() {
        for (double d : new double[] {3.9, 8.1}) {
            look(40, still(d));
            assertEquals(State.NONE, face.state(), "from " + d);
        }
        for (double d : new double[] {4, 8}) {
            FaceOff one = new FaceOff();
            for (int i = 0; i < 20; i++) one.tick(still(d));
            assertEquals(State.WALKING, one.state(), "from " + d);
        }
    }

    @Test
    void fromTheFifthItComesNoCloser() {
        look(4, still(6));
        assertFalse(face.holds());
        face.tick(still(6));
        assertTrue(face.holds());
        face.tick(moving(6));
        assertFalse(face.holds());
    }

    @Test
    void everyConditionCounts() {
        for (Facts one : List.of(new Facts(6, false, true, true, true, false, false), new Facts(6, true, false, true, true, false, false),
                new Facts(6, true, true, false, true, false, false), new Facts(6, true, true, true, false, false, false))) {
            look(30, one);
            assertEquals(State.NONE, face.state(), one.toString());
        }
    }

    @Test
    void notOnceSomebodyHasStruck() {
        face.spoil();
        look(40, still(6));
        assertEquals(State.NONE, face.state());
        face.forget();
        begin();
    }

    /** Whoever has accepted may let go of the guard: a parry has to be pressed again. */
    @Test
    void theGuardMayComeDown() {
        begin();
        look(10, new Facts(5, true, false, true, true, false, false));
        assertEquals(State.WALKING, face.state());
    }

    @Test
    void movingEndsItWithoutPunishment() {
        begin();
        assertEquals(State.CANCELLED, face.tick(moving(5)));
        assertFalse(face.on());
        face = again();
        strike();
        assertEquals(State.CANCELLED, face.tick(striking(2.4, false)));
        look(FaceOff.ACCEPTED, still(6));
        assertEquals(State.WALKING, face.state(), "And they may ask for it again.");
    }

    /** Without a guard there is only the step out of it. */
    @Test
    void withoutAGuardTheStepIsTheAnswer() {
        strike();
        assertEquals(State.STRIKING, face.tick(new Facts(2.4, true, true, false, true, true, true)));
        face.answered(true);
        assertEquals(State.WON, face.state());
    }

    @Test
    void aStepIsNoAnswerForWhoeverHasAGuard() {
        strike();
        face.answered(false);
        assertEquals(State.STRIKING, face.state());
    }

    @Test
    void itLastsEightSecondsAtMost() {
        begin();
        look(FaceOff.GIVES_UP, still(6));
        assertEquals(State.WALKING, face.state());
        assertEquals(State.CANCELLED, face.tick(still(6)));
        look(40, still(6));
        assertEquals(State.NONE, face.state(), "It cannot get there: another one would only keep the others away.");
    }

    /** From as far as it may begin, with both feints and as slowly as they may come, there is time enough. */
    @Test
    void thereIsTimeForTheLongestOne() {
        double walk = (FaceOff.FARTHEST - FaceOff.STRIKES_FROM) / FaceOff.PACE;
        int most = FaceOff.attack(BLOW, "feint", n -> n - 1).firstImpact();
        assertTrue(walk + most < FaceOff.GIVES_UP, walk + " and " + most);
    }

    @Test
    void whatComesOfIt() {
        strike();
        face.answered(true);
        assertEquals(State.WON, face.state());
        assertFalse(face.on());

        face = again();
        strike();
        face.tick(striking(2.4, true));
        assertEquals(State.LOST, face.tick(still(2.4)));
        look(40, still(6));
        assertEquals(State.NONE, face.state(), "It has struck: from here on it is a common fight.");
    }

    @Test
    void anotherWhoWoundsItEndsIt() {
        begin();
        face.wounded();
        assertEquals(State.CANCELLED, face.state());
        look(40, still(6));
        assertEquals(State.NONE, face.state());
    }

    @Test
    void nothingIsAnsweredBeforeItStrikes() {
        begin();
        face.answered(true);
        assertEquals(State.WALKING, face.state());
    }

    @Test
    void oneOrTwoFeintsAndTheBlow() {
        Random random = new Random(7);
        Set<Integer> feints = new HashSet<>();
        Set<Integer> gaps = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            List<Blow> blows = FaceOff.attack(BLOW, "feint", random::nextInt).blows();
            feints.add(blows.size() - 1);
            assertEquals(BLOW, blows.getLast());
            for (Blow blow : blows.subList(0, blows.size() - 1)) {
                assertTrue(blow.isFeint());
                assertEquals(8, blow.windup());
                gaps.add(blow.recovery());
            }
        }
        assertEquals(Set.of(1, 2), feints);
        assertEquals(6, gaps.stream().min(Integer::compare).orElseThrow());
        assertEquals(14, gaps.stream().max(Integer::compare).orElseThrow());
    }

    @Test
    void onlyWhoeverTakesIt() {
        assertTrue(FaceOff.accepts((FaceOff.Taker) () -> true));
        assertFalse(FaceOff.accepts((FaceOff.Taker) () -> false));
        assertFalse(FaceOff.accepts("a bow"));
        assertFalse(FaceOff.accepts(null));
    }

    private static FaceOff again() { return new FaceOff(); }

    /** Whether it hurts them or meets a guard that was up all the time: only that blow, and it is over. */
    @Test
    void whoeverIsHitLosesNothingElse() {
        strike();
        face.tick(striking(2.4, true));
        face.landed();
        assertEquals(State.LOST, face.state());
        assertFalse(face.on());
        look(40, still(6));
        assertEquals(State.NONE, face.state(), "There is no second one.");
        face.landed();
        assertEquals(State.NONE, face.state(), "Any other blow is not of it.");
    }
}
