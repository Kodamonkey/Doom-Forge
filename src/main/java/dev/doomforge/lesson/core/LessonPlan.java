package dev.doomforge.lesson.core;

import static dev.doomforge.lesson.core.LessonStep.step;

import dev.doomforge.saga.core.Gift;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * The lessons of the Small Anvil: each one is a table of three steps, and {@link LessonEngine} gives them all. They are
 * saved by name and travel by position: new ones go at the end, and none is ever renamed.
 */
public enum LessonPlan {
    BEAT(Set.of(), step(Goal.THREE_IN_A_ROW), step(Goal.TWO_ON_THE_BEAT), step(Goal.TWO_SERIES)),
    DASH(Set.of(), step(Goal.OVER_THE_HOLE).over(4), step(Goal.DASH_STRIKE), step(Goal.THROUGH_AND_STRIKE, Swing.SLASH, 22)),
    ROLL(Set.of(), step(Goal.STRIKE_THEN_ROLL), step(Goal.UNDER, Swing.SWEEP, 22), step(Goal.UNDER_AND_STRIKE, Swing.SWEEP, 22)),
    PARRY(Set.of(), step(Goal.PARRY_ONE, Swing.SLASH, 22), step(Goal.PARRY_TWO_OF_THREE, Swing.SLASH, 14),
            step(Goal.HAMMERING, Swing.SLASH, 12).with(Need.HAMMERING)),
    CRITICAL(Set.of(Gift.BREAK), step(Goal.MARKS_AND_HOLD), step(Goal.PARRY_AND_CRITICAL, Swing.SLASH, 22),
            step(Goal.BREAK).with(Need.BREAK));

    private final Set<Gift> lends;
    private final List<LessonStep> steps;

    LessonPlan(Set<Gift> lends, LessonStep... steps) {
        this.lends = lends;
        this.steps = List.of(steps);
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public static Optional<LessonPlan> of(String id) {
        return Arrays.stream(values()).filter(plan -> plan.id().equals(id)).findFirst();
    }

    public List<LessonStep> steps() { return steps; }

    /** Of the saga, for as long as it lasts. */
    public Set<Gift> lends() { return lends; }

    /** The rows that can be taught, by their place in the table. */
    List<Integer> open(Predicate<Need> has) {
        return IntStream.range(0, steps.size()).filter(row -> steps.get(row).need() == Need.NONE || has.test(steps.get(row).need()))
                .boxed().toList();
    }
}
