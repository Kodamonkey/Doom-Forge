package dev.doomforge.lesson.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.lesson.core.LessonEngine.News;
import dev.doomforge.lesson.core.Sign.Answer;
import org.junit.jupiter.api.Test;

class LessonEngineTest {
    private LessonEngine engine;

    private void start(LessonPlan plan, int from) { engine = new LessonEngine(plan, from, need -> false); }

    private News hurt(Cause why) { return engine.see(new Sign.Blow(Answer.HURT, why), 0); }

    private News fail(int times, Cause why) {
        News last = News.NOTHING;
        for (int i = 0; i < times; i++) last = hurt(why);
        return last;
    }

    @Test
    void threeFailuresShowItAgainAndSayTheUsualCause() {
        start(LessonPlan.PARRY, 0);
        assertEquals(News.FAILED, hurt(Cause.LATE));
        assertNull(engine.cause(), "nothing is said of the first ones");
        assertEquals(News.FAILED, hurt(Cause.LATE));
        assertNull(engine.cause());
        assertEquals(News.SHOW, hurt(Cause.EARLY));
        assertEquals(Cause.LATE, engine.cause());
        assertEquals(22, engine.warning());
        assertEquals(News.FAILED, hurt(Cause.FAR));
        assertEquals(Cause.FAR, engine.cause(), "from then on, that of each one");
    }

    @Test
    void ofAsManyTheLastOneIsSaid() {
        start(LessonPlan.PARRY, 0);
        hurt(Cause.LATE);
        hurt(null);
        assertEquals(News.SHOW, hurt(Cause.EARLY));
        assertEquals(Cause.EARLY, engine.cause());
    }

    @Test
    void threeWithoutACauseSayNone() {
        start(LessonPlan.ROLL, 1);
        assertEquals(News.SHOW, fail(3, null));
        assertNull(engine.cause());
    }

    @Test
    void sixMakeTheWarningLonger() {
        start(LessonPlan.PARRY, 0);
        assertEquals(News.FAILED, fail(5, Cause.LATE));
        assertEquals(22, engine.warning());
        assertEquals(News.SHOW, hurt(Cause.LATE));
        assertEquals(28, engine.warning());
        fail(3, Cause.LATE);
        assertEquals(28, engine.warning(), "once");
    }

    @Test
    void sixMakeTheHoleNarrower() {
        start(LessonPlan.DASH, 0);
        assertEquals(4, engine.gap());
        for (int i = 0; i < 6; i++) engine.see(new Sign.Leap(false, Cause.LATE), 0);
        assertEquals(3, engine.gap());
    }

    @Test
    void tenLeaveItForToday() {
        start(LessonPlan.PARRY, 1);
        int failures = 0;
        News news = News.NOTHING;
        while (news != News.PUT_OFF) {
            for (int i = 0; i < 3; i++) news = hurt(Cause.LATE); // A round is three blows.
            failures++;
            assertEquals(failures == 10 ? News.PUT_OFF : failures % 3 == 0 ? News.SHOW : News.FAILED, news, "" + failures);
        }
        assertTrue(engine.over());
        assertFalse(engine.done());
        assertEquals(1, engine.row(), "the step to come back to");
        assertEquals(News.NOTHING, hurt(Cause.LATE));
    }

    @Test
    void eachStepCountsItsOwnFailures() {
        start(LessonPlan.PARRY, 0);
        fail(7, Cause.LATE);
        assertEquals(News.STEP, engine.see(new Sign.Blow(Answer.PARRIED, null), 0));
        assertEquals(1, engine.row());
        assertEquals(0, engine.failures());
        assertNull(engine.cause());
        assertEquals(14, engine.warning());
    }

    @Test
    void theLastStepThatThereIsEndsIt() {
        start(LessonPlan.PARRY, 1);
        assertEquals(2, engine.number());
        assertEquals(2, engine.of());
        engine.see(new Sign.Blow(Answer.PARRIED, null), 0);
        assertEquals(News.DONE, engine.see(new Sign.Blow(Answer.JUST_PARRIED, null), 0));
        assertTrue(engine.done());
        assertTrue(engine.over());
    }

    @Test
    void whoComesBackBeginsWhereTheyLeft() {
        start(LessonPlan.ROLL, 2);
        assertEquals(Goal.UNDER_AND_STRIKE, engine.step().goal());
        assertEquals(3, engine.number());
        start(LessonPlan.PARRY, 2);
        assertEquals(0, engine.row(), "that row does not exist yet: from the start");
        start(LessonPlan.PARRY, 40);
        assertEquals(0, engine.row());
        start(LessonPlan.PARRY, -1);
        assertEquals(0, engine.row());
    }

    @Test
    void showingItAgainStartsTheAttemptOver() {
        start(LessonPlan.PARRY, 1);
        engine.see(new Sign.Blow(Answer.PARRIED, null), 0);
        engine.again();
        assertEquals(Mark.EMPTY, engine.marks().getFirst());
    }
}
