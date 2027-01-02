package dev.doomforge.lesson.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.saga.core.Gift;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LessonPlanTest {
    @Test
    void aLessonIsATableOfThreeSteps() {
        for (LessonPlan plan : LessonPlan.values()) {
            assertEquals(3, plan.steps().size(), plan.id());
        }
    }

    @Test
    void theirNamesAreSavedAndNeverChange() {
        assertEquals(List.of("beat", "dash", "roll", "parry", "critical"),
                Arrays.stream(LessonPlan.values()).map(LessonPlan::id).toList());
        assertEquals(LessonPlan.PARRY, LessonPlan.of("parry").orElseThrow());
        assertTrue(LessonPlan.of("2").isEmpty());
    }

    @Test
    void noTwoStepsSayTheSame() {
        Set<String> ids = new HashSet<>();
        for (LessonPlan plan : LessonPlan.values()) {
            plan.steps().forEach(step -> assertTrue(ids.add(step.goal().id()), step.goal().id()));
        }
    }

    @Test
    void theBlowsWarnWhatTheDesignSays() {
        assertEquals(List.of(0, 0, 22), warnings(LessonPlan.DASH));
        assertEquals(List.of(0, 22, 22), warnings(LessonPlan.ROLL));
        assertEquals(List.of(22, 14, 12), warnings(LessonPlan.PARRY));
        assertEquals(List.of(0, 22, 0), warnings(LessonPlan.CRITICAL));
        assertEquals(4, LessonPlan.DASH.steps().getFirst().gap());
    }

    private static List<Integer> warnings(LessonPlan plan) {
        return plan.steps().stream().map(step -> step.swing() == Swing.NONE ? 0 : step.warning()).toList();
    }

    @Test
    void whatTheSagaDoesNotHaveYetIsLeftOut() {
        assertEquals(List.of(0, 1), LessonPlan.PARRY.open(need -> false));
        assertEquals(List.of(0, 1), LessonPlan.CRITICAL.open(need -> false));
        assertEquals(List.of(0, 1, 2), LessonPlan.CRITICAL.open(need -> need == Need.BREAK));
        assertEquals(List.of(0, 1, 2), LessonPlan.BEAT.open(need -> false));
    }

    @Test
    void theBreakWakesUpByItselfWithItsStrike() {
        assertEquals(MoveTable.SWORD.moves().contains(Move.FINISHER), Need.BREAK.met());
        assertTrue(Need.NONE.met());
        assertEquals(Set.of(Gift.BREAK), LessonPlan.CRITICAL.lends());
    }
}
