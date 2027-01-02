package dev.doomforge.lesson.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.lesson.core.Show.Act;
import dev.doomforge.lesson.core.Show.Place;
import org.junit.jupiter.api.Test;

/** What the shadow does is what the step asks for. */
class ShowTest {
    private static int at(Show show, Act act) {
        return show.cues().stream().filter(cue -> cue.act() == act).mapToInt(Show.Cue::tick).findFirst().orElseThrow();
    }

    private static Show of(LessonPlan plan, int row) { return Show.of(plan.steps().get(row)); }

    @Test
    void everyStepIsShownToItsEnd() {
        for (LessonPlan plan : LessonPlan.values()) {
            for (LessonStep step : plan.steps()) {
                Show show = Show.of(step);
                assertTrue(!show.cues().isEmpty(), step.goal().id());
                show.cues().forEach(cue -> assertTrue(cue.tick() >= 0 && cue.tick() + 10 <= show.ticks(), step.goal().id()));
                assertEquals(step.swing() != Swing.NONE, show.lands() > 0, step.goal().id());
                assertTrue(show.ticks() <= 90, "nobody waits longer: " + step.goal().id());
                // It never jumps from one place to another.
                for (int tick = 0; tick < show.ticks(); tick++) {
                    assertTrue(Math.abs(show.at(tick + 1).away() - show.at(tick).away()) <= 1.2, step.goal().id() + " " + tick);
                }
            }
        }
    }

    @Test
    void theBeatIsOnTheBeat() {
        Show show = of(LessonPlan.BEAT, 1);
        assertEquals(7, at(show, Act.SLASH_2) - at(show, Act.SLASH_1));
        assertEquals(7, at(show, Act.SLASH_3) - at(show, Act.SLASH_2));
        assertEquals(6, of(LessonPlan.BEAT, 2).cues().size());
    }

    @Test
    void theParryIsUpJustBeforeTheBlow() {
        for (int row = 0; row < 2; row++) {
            Show show = of(LessonPlan.PARRY, row);
            int guard = at(show, Act.GUARD);
            assertTrue(show.lands() - guard > 0 && show.lands() - guard <= 2);
            assertEquals(show.lands(), at(show, Act.PARRY));
            assertEquals(show.lands() - LessonPlan.PARRY.steps().get(row).warning(), show.warns());
        }
    }

    @Test
    void itIsLowWhenTheSweepGoesOver() {
        Show show = of(LessonPlan.ROLL, 1);
        int roll = at(show, Act.ROLL);
        assertTrue(show.lands() >= roll && show.lands() - roll < 4, "low for four ticks");
    }

    @Test
    void itDashesThroughTheSlash() {
        Show show = of(LessonPlan.DASH, 2);
        int dash = at(show, Act.DASH);
        assertTrue(show.lands() > dash && show.lands() - dash < 8);
        assertTrue(at(show, Act.DASH_STRIKE) > dash);
    }

    @Test
    void itFliesOverTheHole() {
        Show show = of(LessonPlan.DASH, 0);
        assertTrue(show.at(0).away() > Show.HOLE_TO && show.at(show.ticks()).away() < Show.HOLE_FROM);
        for (int tick = 0; tick <= show.ticks(); tick++) {
            Place place = show.at(tick);
            assertTrue(place.away() <= Show.HOLE_FROM || place.away() >= Show.HOLE_TO || place.up() > 0, "tick " + tick);
        }
    }
}
