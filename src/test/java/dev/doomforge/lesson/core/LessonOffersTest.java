package dev.doomforge.lesson.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.lesson.core.LessonOffers.Facts;
import dev.doomforge.saga.core.Lessons;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LessonOffersTest {
    private static final long LATER = 200_000;
    private static final Set<String> ALL_USED = Set.of("beat", "dash", "roll", "parry", "critical");

    private static Facts facts(long played, int deaths, boolean badGuards) {
        return new Facts(played, deaths, badGuards, Map.of());
    }

    private static Lessons used(String... used) { return Lessons.NONE.using(Set.of(used)); }

    @Test
    void nothingWithoutAReason() {
        assertEquals(Optional.empty(), LessonOffers.next(facts(LATER, 2, false), Lessons.NONE));
    }

    @Test
    void nothingInTheFirstHalfAnHour() {
        assertEquals(Optional.empty(), LessonOffers.next(facts(35_999, 3, true), Lessons.NONE));
        assertTrue(LessonOffers.next(facts(36_000, 3, true), Lessons.NONE).isPresent());
    }

    @Test
    void threeDeathsToTheSameRivalBringADefenceFirst() {
        Facts facts = facts(LATER, 3, false);
        assertEquals(Optional.of(LessonPlan.ROLL), LessonOffers.next(facts, Lessons.NONE));
        assertEquals(Optional.of(LessonPlan.DASH), LessonOffers.next(facts, used("roll")));
        assertEquals(Optional.of(LessonPlan.PARRY), LessonOffers.next(facts, used("roll").finishing("dash")));
        assertEquals(Optional.empty(), LessonOffers.next(facts, Lessons.NONE.using(ALL_USED)), "nothing that they already use");
    }

    @Test
    void guardsAtTheWrongTimeBringTheParryEvenIfOneCameOut() {
        Facts facts = facts(LATER, 0, true);
        assertEquals(Optional.of(LessonPlan.PARRY), LessonOffers.next(facts, used("parry")));
        assertEquals(Optional.empty(), LessonOffers.next(facts, Lessons.NONE.finishing("parry")));
        assertEquals(Optional.empty(), LessonOffers.next(facts, Lessons.NONE.skipping("parry")));
    }

    @Test
    void twentyMinutesWithoutUsingIt() {
        Map<LessonPlan, Long> idle = new EnumMap<>(LessonPlan.class);
        idle.put(LessonPlan.BEAT, 23_999L);
        idle.put(LessonPlan.CRITICAL, 24_000L);
        Facts facts = new Facts(LATER, 0, false, idle);
        assertEquals(Optional.of(LessonPlan.CRITICAL), LessonOffers.next(facts, Lessons.NONE));
        assertEquals(Optional.empty(), LessonOffers.next(facts, used("critical")));
    }

    @Test
    void twiceEachInTheWholeGame() {
        Facts facts = facts(LATER, 0, true);
        Lessons lessons = Lessons.NONE;
        for (int i = 0; i < 2; i++) {
            LessonPlan next = LessonOffers.next(facts, lessons).orElseThrow();
            lessons = lessons.offering(next.id());
            assertFalse(lessons.caughtUp());
            lessons = lessons.withdrawing();
            assertTrue(lessons.caughtUp(), "whoever does not answer is not kept waiting");
        }
        assertEquals(Optional.empty(), LessonOffers.next(facts, lessons));
    }

    @Test
    void oneThatWaitsIsNotJoinedByAnother() {
        assertEquals(Optional.empty(), LessonOffers.next(facts(LATER, 3, true), Lessons.NONE.offering("beat")));
    }

    @Test
    void eightOfTheLastTenGuards() {
        GuardLog log = new GuardLog();
        for (int i = 0; i < 9; i++) log.add(false);
        assertFalse(log.bad(), "not ten yet");
        log.add(true);
        assertTrue(log.bad());
        log.add(true);
        assertTrue(log.bad());
        log.add(true);
        assertFalse(log.bad(), "three of the last ten were good");
        log.clear();
        for (int i = 0; i < 8; i++) log.add(false);
        assertFalse(log.bad());
    }

    @Test
    void toUseTheForgeAgainAtOnceIsNotAnAnswer() {
        assertFalse(LessonOffers.hasHadTheirSay(0));
        assertFalse(LessonOffers.hasHadTheirSay(2399));
        assertTrue(LessonOffers.hasHadTheirSay(2400));
    }
}
