package dev.doomforge.story.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.saga.core.Story;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SceneScriptTest {
    private static final SceneScript WELL = SceneScript.of(1, "well");

    @Test
    void itsTextsAreNamedAfterIt() {
        SceneScript script = SceneScript.of(3, "bridge").say("clavo", 2).say("ember", "saga.doomforge.prophecy");
        assertEquals(List.of(new Line("clavo", "saga.doomforge.3.bridge.2"), new Line("ember", "saga.doomforge.prophecy")), script.lines());
    }

    @Test
    void nobodySaysMoreThanThreeLinesInARow() {
        SceneScript three = WELL.say("zarza", 1).say("yesca", 2).say("zarza", 3);
        assertThrows(IllegalArgumentException.class, () -> three.say("zarza", 4));
        assertEquals(4, three.hold(10).say("zarza", 4).lines().size());
    }

    @Test
    void linesOfDifferentWaysAreNotInARow() {
        SceneScript two = WELL.say("zarza", 1).say("zarza", 2);
        SceneScript either = two.only("late", s -> s.say("zarza", 3)).except("late", s -> s.say("zarza", 4));
        assertEquals(4, either.lines().size());
        assertThrows(IllegalArgumentException.class, () -> either.say("zarza", 5));
        assertThrows(IllegalArgumentException.class, () -> two.only("late", s -> s.say("zarza", 3).say("zarza", 4)));
    }

    @Test
    void eachStepGivesAnotherScript() {
        WELL.say("zarza", 1);
        assertTrue(WELL.lines().isEmpty());
    }

    @Test
    void waysInsideWays() {
        SceneScript script = WELL.only("a", s -> s.except("b", in -> in.cue("only_a")));
        assertTrue(script.rows().getFirst().holds(Set.of("a")));
        assertTrue(!script.rows().getFirst().holds(Set.of("a", "b")) && !script.rows().getFirst().holds(Set.of()));
    }

    @Test
    void whatIsLeftOfIt() {
        SceneScript script = WELL.say("zarza", 1).only("late", s -> s.say("zarza", 2)).cue("door");
        assertEquals("saga.doomforge.1.well.1", script.again(Set.of()).orElseThrow().lines().getFirst().key());
        assertEquals("saga.doomforge.1.well.2", script.again(Set.of("late")).orElseThrow().lines().getFirst().key());
        assertEquals("well", script.again(Set.of()).orElseThrow().name());
        assertEquals(Optional.empty(), script.fight().again(Set.of()));
        assertEquals(Optional.empty(), WELL.cue("door").again(Set.of()));
    }

    @Test
    void clicksHaveTheirName() {
        assertEquals(Optional.of("zarza"), SceneScript.touched(SceneScript.touch("zarza")));
        assertEquals(Optional.empty(), SceneScript.touched("won"));
    }

    @Test
    void whatCannotBeAScene() {
        assertThrows(IllegalArgumentException.class, () -> SceneScript.of(1, " "));
        assertThrows(IllegalArgumentException.class, () -> WELL.until());
        assertThrows(IllegalArgumentException.class, () -> WELL.say("", 1));
    }

    @Test
    void theLongestTranslationCounts() {
        Words words = Words.of(List.of(Map.of("a", "One two."), Map.of("a", "Uno dos tres cuatro cinco seis siete.")));
        assertEquals(30 + 37, words.ticks(new Line("zarza", "a")));
        assertTrue(!words.brief(new Line("zarza", "a")));
        assertEquals(90, words.ticks(new Line("zarza", "missing")));
        assertTrue(!words.brief(new Line("zarza", "missing")));
    }

    @Test
    void aMissionOnlyGoesForward() {
        Story story = Story.NEW;
        assertEquals(Optional.empty(), Mission.of(story, "water"));
        story = Mission.HEARD.reach(story, "water");
        assertEquals(Optional.of(Mission.HEARD), Mission.of(story, "water"));
        story = Mission.DONE.reach(story, "water");
        story = Mission.ACCEPTED.reach(story, "water");
        assertEquals(Optional.of(Mission.DONE), Mission.of(story, "water"));
        assertTrue(Mission.HEARD.reached(story, "water") && !Mission.TOLD.reached(story, "water"));
        assertEquals(Optional.of(Mission.TOLD), Mission.of(story.mission("water", 9), "water"));
    }
}
