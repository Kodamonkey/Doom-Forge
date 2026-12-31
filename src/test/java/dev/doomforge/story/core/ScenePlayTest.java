package dev.doomforge.story.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.story.core.ScenePlay.State;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScenePlayTest {
    private static final Words WORDS = Words.of(List.of(
            Map.of("saga.doomforge.1.well.1", "0123456789", "saga.doomforge.1.well.2", "one two three four five six seven")));
    /** The first line: thirty and one for each letter. */
    private static final int FIRST = 40;
    /** The second has thirty-three. */
    private static final int SECOND = 63;
    private static final SceneScript WELL = SceneScript.of(1, "well");

    private final List<Step> acts = new ArrayList<>();

    private State run(ScenePlay play, int ticks, boolean attended, boolean danger) {
        State state = State.PLAYING;
        for (int i = 0; i < ticks; i++) {
            state = play.tick(attended, danger, acts::add);
        }
        return state;
    }

    private State run(ScenePlay play, int ticks) {
        return run(play, ticks, true, false);
    }

    private static ScenePlay play(SceneScript script) {
        return new ScenePlay(script, WORDS, Set.of());
    }

    private static Optional<String> said(ScenePlay play) {
        return play.saying().map(Line::key);
    }

    private static Optional<String> line(int n) {
        return Optional.of("saga.doomforge.1.well." + n);
    }

    @Test
    void eachLineIsThereAsLongAsItTakesToRead() {
        ScenePlay play = play(WELL.say("zarza", 1).say("yesca", 2));
        run(play, 1);
        assertEquals(line(1), said(play));
        assertEquals(FIRST, play.left());
        run(play, FIRST - 1);
        assertEquals(line(1), said(play));
        assertEquals(1, play.left());
        run(play, 1);
        assertEquals("yesca", play.saying().orElseThrow().speaker());
        assertEquals(State.PLAYING, run(play, SECOND - 1));
        assertEquals(State.OVER, run(play, 1));
        assertTrue(play.saying().isEmpty());
    }

    @Test
    void whatHasNoWordsHappensInItsTurn() {
        ScenePlay play = play(WELL.cue("door").hold(5).cue("bell").reach("water", Mission.HEARD));
        run(play, 1);
        assertEquals(List.of(new Step.Cue("door")), acts);
        run(play, 4);
        assertEquals(1, acts.size());
        assertEquals(State.OVER, run(play, 1));
        assertEquals(List.of(new Step.Cue("door"), new Step.Cue("bell"), new Step.Reach("water", Mission.HEARD)), acts);
        assertEquals(State.OVER, run(play, 5));
        assertEquals(3, acts.size(), "what is over does nothing more");
    }

    @Test
    void itWaitsForWhatThePlayerDoes() {
        ScenePlay play = play(WELL.until("parried", "gave_up").only("parried", s -> s.cue("cheer")).except("parried", s -> s.cue("sigh")));
        assertEquals(State.PLAYING, run(play, 1000));
        assertEquals(Set.of("parried", "gave_up"), play.awaited());
        play.signal("parried");
        assertEquals(State.OVER, run(play, 1));
        assertEquals(List.of(new Step.Cue("cheer")), acts);
    }

    @Test
    void whatAlreadyHappenedIsNotAskedForAgain() {
        ScenePlay play = play(WELL.hold(5).until("parried"));
        run(play, 1);
        play.signal("parried");
        assertEquals(State.OVER, run(play, 5));
    }

    @Test
    void itDoesNotWaitForEverIfItSaysSo() {
        ScenePlay play = play(WELL.until(10, "parried").except("parried", s -> s.cue("sigh")));
        assertEquals(State.PLAYING, run(play, 10));
        assertEquals(State.OVER, run(play, 1));
        assertEquals(1, acts.size());
    }

    @Test
    void leftHalfDoneItIsLeftAndSaysSo() {
        ScenePlay play = play(WELL.say("zarza", 1).cue("gift"));
        run(play, 10);
        assertEquals(State.PLAYING, run(play, ScenePlay.LEFT_AFTER - 1, false, false));
        assertTrue(play.saying().isEmpty());
        assertEquals(State.LEFT, run(play, 1, false, false));
        assertEquals(State.LEFT, run(play, 100));
        assertTrue(acts.isEmpty());
    }

    @Test
    void whoeverComesBackSoonHearsTheLineWhole() {
        ScenePlay play = play(WELL.say("zarza", 1));
        run(play, FIRST - 1);
        int spoken = play.spoken();
        run(play, ScenePlay.LEFT_AFTER - 1, false, false);
        run(play, 1);
        assertEquals(FIRST, play.left());
        assertEquals(spoken + 1, play.spoken());
    }

    @Test
    void dangerCutsALineAndItIsSaidAgainInCalm() {
        ScenePlay play = play(WELL.say("zarza", 1));
        run(play, 20);
        run(play, 1, true, true);
        assertTrue(play.saying().isEmpty());
        assertTrue(play.held());
        run(play, ScenePlay.CALM - 1);
        assertTrue(play.saying().isEmpty());
        run(play, 1);
        assertEquals(line(1), said(play));
        assertEquals(FIRST, play.left());
        assertFalse(play.held());
    }

    @Test
    void inAFightOnlyAShoutIsHeard() {
        ScenePlay play = play(WELL.fight().say("zarza", 1).say("zarza", 2));
        run(play, 1, true, true);
        assertEquals(line(1), said(play));
        run(play, FIRST, true, true);
        assertTrue(play.held(), "seven words wait");
        run(play, ScenePlay.CALM);
        assertEquals(line(2), said(play));
    }

    @Test
    void aFightCanBeWonWhileInDanger() {
        ScenePlay play = play(WELL.fight().cue("zombies").until("won").cue("cheer"));
        run(play, 100, true, true);
        assertEquals(1, acts.size());
        play.signal("won");
        assertEquals(State.OVER, run(play, 1, true, true));
        assertEquals(2, acts.size());
    }

    @Test
    void nothingHurtsWhoeverListensUnlessThereIsAFight() {
        ScenePlay talk = play(WELL.say("zarza", 1).until("touch:zarza"));
        run(talk, 1);
        assertTrue(talk.shelters());
        run(talk, 1, true, true);
        assertFalse(talk.shelters(), "whoever fights can be hurt");
        run(talk, ScenePlay.CALM);
        assertTrue(talk.shelters());
        run(talk, 1, false, false);
        assertFalse(talk.shelters());
        run(talk, FIRST + 1);
        assertEquals(Set.of("touch:zarza"), talk.awaited());
        assertFalse(talk.shelters(), "it may wait for hours");
        ScenePlay fight = play(WELL.fight().say("zarza", 1));
        run(fight, 1);
        assertFalse(fight.shelters());
    }

    @Test
    void aLineCanBePassed() {
        ScenePlay play = play(WELL.say("zarza", 1).say("zarza", 2).hold(5));
        play.pass();
        run(play, 1);
        assertEquals(line(1), said(play), "nobody was speaking yet");
        play.pass();
        run(play, 1);
        assertEquals(line(2), said(play));
        play.pass();
        run(play, 1);
        play.pass();
        assertEquals(State.PLAYING, run(play, 4), "only words are passed");
        assertEquals(State.OVER, run(play, 1));
    }

    @Test
    void afterADeathNobodyRepeatsThemselves() {
        SceneScript script = WELL.cue("zombies").say("zarza", 1).say("zarza", 2).hold(1);
        ScenePlay first = play(script);
        run(first, FIRST + 5);
        assertEquals(line(2), said(first));
        run(first, ScenePlay.LEFT_AFTER, false, false);
        acts.clear();
        ScenePlay second = new ScenePlay(script, WORDS, Set.of(), first.heard());
        run(second, 1);
        assertEquals(1, acts.size(), "what they did is done again");
        assertEquals(line(2), said(second));
        run(second, ScenePlay.LEFT_AFTER, false, false);
        assertEquals(first.heard(), second.heard(), "dying twice loses nothing");
    }

    @Test
    void whoeverHasSeenItHearsOnlyTheEnd() {
        SceneScript script = WELL.cue("door").say("zarza", 1).say("zarza", 2).reach("water", Mission.HEARD);
        ScenePlay play = play(script.again(Set.of()).orElseThrow());
        run(play, 1);
        assertEquals(line(2), said(play));
        run(play, SECOND - 1);
        assertEquals(State.OVER, run(play, 1));
        assertTrue(acts.isEmpty());
    }

    /** Something said while it waits for them: nothing else moves, and what comes next is not kept waiting. */
    @Test
    void anAsideIsSaidWhileItWaits() {
        ScenePlay play = play(WELL.until("won").say("zarza", 1));
        Line aside = new Line("yesca", "saga.doomforge.1.well.1");
        run(play, 1);
        assertTrue(play.aside(aside));
        assertFalse(play.aside(aside), "one at a time");
        assertEquals("yesca", play.saying().orElseThrow().speaker());
        assertEquals(1, play.spoken());
        assertEquals(FIRST, play.left());
        run(play, FIRST - 1);
        assertTrue(play.saying().isPresent());
        run(play, 1);
        assertTrue(play.saying().isEmpty());
        assertEquals(Set.of("won"), play.awaited());
        play.aside(aside);
        play.signal("won");
        run(play, 1);
        assertEquals("zarza", play.saying().orElseThrow().speaker());
        assertEquals(3, play.spoken());
        assertFalse(play.aside(aside), "somebody is speaking");
    }

    @Test
    void anAsideIsForgottenWhereNobodyHearsIt() {
        ScenePlay play = play(WELL.fight().until("won"));
        run(play, 1);
        play.aside(new Line("yesca", "saga.doomforge.1.well.1"));
        run(play, 1, false, false);
        assertTrue(play.saying().isEmpty());
        run(play, 1);
        assertTrue(play.saying().isEmpty());
        run(play, 1, true, true);
        assertFalse(play.aside(new Line("yesca", "saga.doomforge.1.well.2")), "too long for a fight");
        assertTrue(play.aside(new Line("yesca", "saga.doomforge.1.well.1")));
    }
}
