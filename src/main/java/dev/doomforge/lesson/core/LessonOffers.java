package dev.doomforge.lesson.core;

import dev.doomforge.saga.core.Lessons;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Which lesson is offered to somebody who rests, one at each rest at most. They are never told to take it. */
public final class LessonOffers {
    /** The first half an hour teaches by playing. */
    private static final int FIRST = 36000;
    private static final int TIMES = 2;
    private static final int STAYS = 2400;
    public static final int DEATHS = 3;
    private static final int IDLE = 24000;
    /** What keeps somebody alive goes first. */
    private static final List<LessonPlan> AGAINST_A_RIVAL =
            List.of(LessonPlan.ROLL, LessonPlan.DASH, LessonPlan.PARRY, LessonPlan.CRITICAL, LessonPlan.BEAT);

    /**
     * @param played    ticks in this world
     * @param deaths    the most that one kind of enemy has given them
     * @param badGuards {@link GuardLog#bad}
     * @param idle      ticks that they have been playing without using what each one teaches
     */
    public record Facts(long played, int deaths, boolean badGuards, Map<LessonPlan, Long> idle) {}

    private LessonOffers() {
    }

    /** @param ago ticks since it was offered. Whoever rests again with it unanswered has answered, unless they only came back to the forge */
    public static boolean hasHadTheirSay(long ago) {
        return ago >= STAYS;
    }

    public static Optional<LessonPlan> next(Facts facts, Lessons lessons) {
        if (facts.played() < FIRST || !lessons.caughtUp()) return Optional.empty();
        Predicate<LessonPlan> open = plan -> !lessons.done().contains(plan.id()) && !lessons.skipped().contains(plan.id())
                && lessons.times().getOrDefault(plan.id(), 0) < TIMES;
        // Whoever keeps missing it has not learnt it, even if one came out some day.
        if (facts.badGuards() && open.test(LessonPlan.PARRY)) return Optional.of(LessonPlan.PARRY);
        Predicate<LessonPlan> unused = open.and(plan -> !lessons.used().contains(plan.id()));
        if (facts.deaths() >= DEATHS) {
            Optional<LessonPlan> defence = AGAINST_A_RIVAL.stream().filter(unused).findFirst();
            if (defence.isPresent()) return defence;
        }
        return Arrays.stream(LessonPlan.values())
                .filter(unused.and(plan -> facts.idle().getOrDefault(plan, 0L) >= IDLE)).findFirst();
    }
}
