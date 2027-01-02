package dev.doomforge.lesson.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.combat.core.Move;
import dev.doomforge.lesson.core.Sign.Answer;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What each step takes for done, and what it says of whatever was not. */
class GoalTest {
    private Trial trial;
    private long now = 1000;

    private void start(Goal goal) { trial = goal.trial(); }

    private Outcome see(Sign sign) { return trial.see(sign, now); }

    private Outcome chain(int place, boolean onBeat) {
        now += 8;
        return see(new Sign.Strike(Move.CHAIN, place, onBeat, onBeat ? null : Cause.LATE, true));
    }

    private Outcome strike(Move move, boolean landed) { return see(new Sign.Strike(move, 0, false, null, landed)); }

    private Outcome blow(Answer answer, Cause why) { return see(new Sign.Blow(answer, why)); }

    private Outcome wait(int ticks) {
        Outcome last = Outcome.NOTHING;
        for (int i = 0; i < ticks; i++) {
            now++;
            Outcome seen = see(new Sign.Tick());
            if (seen != Outcome.NOTHING) last = seen;
        }
        return last;
    }

    private static Outcome failed(Cause cause) { return Outcome.failed(cause); }

    // The beat.

    @Test
    void threeInARow() {
        start(Goal.THREE_IN_A_ROW);
        assertEquals(Outcome.CLOSER, chain(0, false));
        assertEquals(List.of(Mark.DONE, Mark.EMPTY, Mark.EMPTY), trial.marks());
        assertEquals(Outcome.CLOSER, chain(1, false));
        assertEquals(Outcome.MET, chain(2, false));
    }

    @Test
    void whoStopsHalfwayWasLate() {
        start(Goal.THREE_IN_A_ROW);
        chain(0, false);
        assertEquals(failed(Cause.LATE), wait(60));
        assertEquals(List.of(Mark.EMPTY, Mark.EMPTY, Mark.EMPTY), trial.marks());
        assertEquals(Outcome.NOTHING, wait(200), "only once");
    }

    @Test
    void startingOverIsLateAndCountsAsTheFirst() {
        start(Goal.THREE_IN_A_ROW);
        chain(0, false);
        assertEquals(failed(Cause.LATE), chain(0, false));
        assertEquals(Outcome.CLOSER, chain(1, false));
        assertEquals(Outcome.MET, chain(2, false));
    }

    @Test
    void oneInTheAirIsTooFarAndTheRestOfItsSeriesIsNothing() {
        start(Goal.THREE_IN_A_ROW);
        assertEquals(failed(Cause.FAR), strike(Move.CHAIN, false));
        assertEquals(Outcome.NOTHING, chain(1, false));
        assertEquals(Outcome.NOTHING, chain(2, false));
        assertEquals(Outcome.CLOSER, chain(0, false));
    }

    @Test
    void bothLinksOnTheBeat() {
        start(Goal.TWO_ON_THE_BEAT);
        assertEquals(List.of(Mark.EMPTY, Mark.EMPTY), trial.marks());
        assertEquals(Outcome.NOTHING, chain(0, false));
        assertEquals(Outcome.CLOSER, chain(1, true));
        assertEquals(List.of(Mark.DONE, Mark.EMPTY), trial.marks());
        assertEquals(Outcome.MET, chain(2, true));
    }

    @Test
    void offTheBeatSaysWhichWayAndSpoilsTheSeries() {
        start(Goal.TWO_ON_THE_BEAT);
        chain(0, false);
        assertEquals(failed(Cause.EARLY), see(new Sign.Strike(Move.CHAIN, 1, false, Cause.EARLY, true)));
        assertEquals(Outcome.NOTHING, chain(2, true));
        chain(0, false);
        chain(1, true);
        assertEquals(Outcome.MET, chain(2, true));
    }

    @Test
    void twoWholeSeriesAndAFailureDoesNotTakeTheFirstAway() {
        start(Goal.TWO_SERIES);
        chain(0, false);
        chain(1, true);
        assertEquals(Outcome.CLOSER, chain(2, true));
        assertEquals(List.of(Mark.DONE, Mark.EMPTY), trial.marks());
        chain(0, false);
        assertEquals(failed(Cause.LATE), chain(1, false));
        assertEquals(List.of(Mark.DONE, Mark.EMPTY), trial.marks());
        trial.again();
        chain(0, false);
        chain(1, true);
        assertEquals(Outcome.MET, chain(2, true));
    }

    // The dash.

    @Test
    void overTheHole() {
        start(Goal.OVER_THE_HOLE);
        assertEquals(failed(Cause.EARLY), see(new Sign.Leap(false, Cause.EARLY)));
        assertEquals(Outcome.MET, see(new Sign.Leap(true, null)));
    }

    @Test
    void theStrikeOfTheDash() {
        start(Goal.DASH_STRIKE);
        assertEquals(Outcome.NOTHING, chain(0, false), "one of the combo is not it, nor is it a mistake");
        see(new Sign.Step(false, Sign.NEVER));
        now += 9;
        assertEquals(failed(Cause.LATE), strike(Move.CHAIN, true), "it was wanted, and came when the dash was over");
        see(new Sign.Step(false, Sign.NEVER));
        assertEquals(failed(Cause.FAR), strike(Move.DASH, false));
        assertEquals(Outcome.MET, strike(Move.DASH, true));
    }

    @Test
    void throughTheSlashAndAStrike() {
        start(Goal.THROUGH_AND_STRIKE);
        assertEquals(failed(Cause.LATE), blow(Answer.HURT, Cause.LATE));
        assertEquals(Outcome.CLOSER, blow(Answer.THROUGH, null));
        assertEquals(List.of(Mark.DONE, Mark.EMPTY), trial.marks());
        assertEquals(Outcome.MET, strike(Move.DASH, true));
    }

    @Test
    void theStrikeMayComeAMomentBeforeTheSlash() {
        start(Goal.THROUGH_AND_STRIKE);
        assertEquals(Outcome.NOTHING, strike(Move.DASH, true));
        now += 2;
        assertEquals(Outcome.MET, blow(Answer.THROUGH, null));
    }

    @Test
    void throughItWithoutAStrikeIsLate() {
        start(Goal.THROUGH_AND_STRIKE);
        blow(Answer.THROUGH, null);
        assertEquals(failed(Cause.LATE), wait(40));
        assertEquals(Outcome.NOTHING, strike(Move.DASH, true), "that one is of no slash");
    }

    @Test
    void anotherAnswerCountsButHasNoCause() {
        start(Goal.THROUGH_AND_STRIKE);
        assertEquals(failed(null), blow(Answer.BLOCKED, Cause.EARLY));
        assertEquals(failed(null), blow(Answer.PARRIED, null));
        assertEquals(failed(Cause.FAR), blow(Answer.AWAY, Cause.EARLY));
    }

    // The roll.

    @Test
    void aStrikeAndARoll() {
        start(Goal.STRIKE_THEN_ROLL);
        assertEquals(failed(Cause.EARLY), see(new Sign.Step(true, Sign.NEVER)));
        assertEquals(failed(Cause.LATE), see(new Sign.Step(true, 30)));
        assertEquals(Outcome.NOTHING, see(new Sign.Step(false, 2)), "a dash");
        assertEquals(failed(Cause.FAR), strike(Move.CHAIN, false));
        assertEquals(Outcome.MET, see(new Sign.Step(true, 2)));
    }

    @Test
    void underTheSweep() {
        start(Goal.UNDER);
        assertEquals(failed(Cause.EARLY), blow(Answer.HURT, Cause.EARLY));
        assertEquals(failed(null), blow(Answer.THROUGH, null));
        assertEquals(Outcome.MET, blow(Answer.UNDER, null));
    }

    @Test
    void underTheSweepAndTheStrikeOfTheRoll() {
        start(Goal.UNDER_AND_STRIKE);
        assertEquals(Outcome.CLOSER, blow(Answer.UNDER, null));
        assertEquals(Outcome.NOTHING, strike(Move.CHAIN, true));
        assertEquals(Outcome.MET, strike(Move.ROLL, true));
    }

    // The parry.

    @Test
    void oneParry() {
        start(Goal.PARRY_ONE);
        assertEquals(failed(Cause.EARLY), blow(Answer.BLOCKED, null), "the guard was already up");
        assertEquals(failed(Cause.LATE), blow(Answer.HURT, Cause.LATE));
        assertEquals(Outcome.MET, blow(Answer.PARRIED, null));
    }

    @Test
    void twoOfThreeAndOneOfThemJust() {
        start(Goal.PARRY_TWO_OF_THREE);
        assertEquals(Outcome.CLOSER, blow(Answer.PARRIED, null));
        assertEquals(Outcome.NOTHING, blow(Answer.HURT, Cause.LATE));
        assertEquals(List.of(Mark.DONE, Mark.MISSED, Mark.EMPTY), trial.marks());
        assertEquals(Outcome.MET, blow(Answer.JUST_PARRIED, null));
        assertEquals(List.of(Mark.DONE, Mark.MISSED, Mark.JUST), trial.marks());
    }

    @Test
    void theRoundIsJudgedAtItsEnd() {
        start(Goal.PARRY_TWO_OF_THREE);
        blow(Answer.JUST_PARRIED, null);
        blow(Answer.HURT, Cause.LATE);
        assertEquals(failed(Cause.LATE), blow(Answer.HURT, Cause.LATE));
        trial.again();
        assertEquals(List.of(Mark.EMPTY, Mark.EMPTY, Mark.EMPTY), trial.marks());
    }

    @Test
    void allParriedAndNoneJustIsEarly() {
        start(Goal.PARRY_TWO_OF_THREE);
        blow(Answer.PARRIED, null);
        blow(Answer.PARRIED, null);
        assertEquals(failed(Cause.EARLY), blow(Answer.PARRIED, null));
    }

    // The critical.

    @Test
    void threeMarksAndHold() {
        start(Goal.MARKS_AND_HOLD);
        assertEquals(List.of(Mark.EMPTY, Mark.EMPTY, Mark.EMPTY), trial.marks());
        assertEquals(Outcome.NOTHING, see(new Sign.Lit(1)));
        assertEquals(List.of(Mark.DONE, Mark.EMPTY, Mark.EMPTY), trial.marks());
        see(new Sign.Lit(3));
        assertEquals(Outcome.NOTHING, chain(0, false));
        assertEquals(Outcome.NOTHING, chain(1, false));
        assertEquals(failed(Cause.EARLY), chain(2, false), "always let go of before its time");
        assertEquals(failed(Cause.FAR), strike(Move.CRITICAL, false));
        assertEquals(Outcome.MET, strike(Move.CRITICAL, true));
    }

    @Test
    void openedAndAClick() {
        start(Goal.PARRY_AND_CRITICAL);
        assertEquals(failed(Cause.EARLY), blow(Answer.BLOCKED, null));
        assertEquals(Outcome.CLOSER, blow(Answer.PARRIED, null));
        assertEquals(Outcome.MET, strike(Move.CRITICAL, true));
        start(Goal.PARRY_AND_CRITICAL);
        blow(Answer.JUST_PARRIED, null);
        assertEquals(failed(Cause.LATE), wait(80));
    }

    @Test
    void theBreak() {
        start(Goal.BREAK);
        assertEquals(Outcome.NOTHING, chain(0, false));
        assertEquals(failed(Cause.FAR), strike(Move.FINISHER, false));
        assertEquals(Outcome.MET, strike(Move.FINISHER, true));
    }
}
