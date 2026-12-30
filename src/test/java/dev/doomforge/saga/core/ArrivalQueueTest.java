package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.progress.core.Seal;
import dev.doomforge.saga.core.ArrivalQueue.Facts;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArrivalQueueTest {
    private static final Set<Seal> ALL_SEALS = EnumSet.allOf(Seal.class);

    private static Facts facts(int delivery, int chapter, boolean late, boolean vhal, Set<Seal> seals, Set<Gift> had) {
        return new Facts(delivery, chapter, late, vhal, seals, had, true);
    }

    /** What comes at one rest after another, until nothing does. */
    private static List<Arrival> rests(int delivery, int chapter, boolean late, boolean vhal, Set<Seal> seals, Set<Gift> had) {
        Set<Gift> now = EnumSet.noneOf(Gift.class);
        now.addAll(had);
        List<Arrival> came = new ArrayList<>();
        for (int rest = 0; rest < 20; rest++) {
            Optional<Arrival> next = ArrivalQueue.next(facts(delivery, chapter, late, vhal, seals, now));
            if (next.isEmpty()) {
                return came;
            }
            came.add(next.get());
            now.addAll(next.get().missing(now, delivery));
        }
        throw new AssertionError("it never ends: " + came);
    }

    @Test
    void afterVhalOneThingAtEachRestInTheOrderOfANewGame() {
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO), rests(1, 2, true, true, ALL_SEALS, Set.of()));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO, Arrival.THREE_CHAIRS),
                rests(2, 2, true, true, ALL_SEALS, Set.of()));
    }

    @Test
    void whatTheFirstDeliveryGaveIsNotGivenAgainInTheSecond() {
        Set<Gift> first = Gift.allBuilt();
        assertEquals(List.of(Arrival.THREE_CHAIRS), rests(2, 2, true, true, ALL_SEALS, first));
        assertEquals(List.of(), rests(1, 2, true, true, ALL_SEALS, first));
    }

    @Test
    void whileVhalLivesOnlyWhatTheBeatenGuardiansOwe() {
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA), rests(2, 1, true, false, Set.of(), Set.of()));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO),
                rests(2, 1, true, false, Set.of(Seal.OREN), Set.of()));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.GORM),
                rests(2, 1, true, false, Set.of(Seal.GORM), Set.of()));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO, Arrival.YSRA, Arrival.GORM),
                rests(2, 1, true, false, ALL_SEALS, Set.of()), "no farewell before Vhal");
    }

    /** Whoever beats Ysra or Gorm playing the first delivery is paid in the second. */
    @Test
    void theGuardiansPayWhoBeatThemBeforeTheirGiftExisted() {
        Set<Gift> first = Gift.allBuilt();
        assertEquals(List.of(), rests(1, 1, false, false, ALL_SEALS, first));
        assertEquals(List.of(Arrival.YSRA, Arrival.GORM), rests(2, 1, false, false, ALL_SEALS, first));
    }

    @Test
    void aNewGameTellsItsOwnStart() {
        assertEquals(List.of(), rests(1, 1, false, false, Set.of(), Set.of()));
        assertEquals(List.of(Arrival.CALAMO), rests(1, 1, false, false, Set.of(Seal.OREN), Set.of()),
                "if they left before Oren could teach them");
    }

    @Test
    void aFriendWhoComesToAWorldThatIsAheadMissedTheStart() {
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA), rests(1, 2, false, false, Set.of(), Set.of()));
    }

    @Test
    void aLessonThatWaitsHoldsTheNext() {
        Facts waiting = new Facts(1, 2, true, true, ALL_SEALS, Set.of(), false);
        assertEquals(Optional.empty(), ArrivalQueue.next(waiting));
    }

    /** Given in two halves, or with one of them closed by the server, it brings what is left and never stops the rest. */
    @Test
    void itBringsOnlyWhatIsMissing() {
        assertEquals(Set.of(Gift.SILENT_STRIKE), Arrival.ZARZA.missing(Set.of(Gift.LOOSE_BODY), 1));
        assertEquals(List.of(Arrival.YESCA), rests(1, 1, true, false, Set.of(), Set.of(Gift.LOOSE_BODY, Gift.SILENT_STRIKE)));
    }

    @Test
    void theSecondChapterBeginsWhenNothingOfTheFirstIsLeft() {
        Set<Gift> first = Gift.allBuilt();
        assertFalse(ArrivalQueue.emptied(facts(1, 2, true, true, ALL_SEALS, first)), "the rest of it is still to come");
        Set<Gift> both = EnumSet.copyOf(first);
        both.addAll(Arrival.THREE_CHAIRS.gifts());
        assertTrue(ArrivalQueue.emptied(facts(2, 2, true, true, ALL_SEALS, both)));
        assertFalse(ArrivalQueue.emptied(facts(2, 1, true, false, ALL_SEALS, both)), "Vhal lives");
    }

    @Test
    void theFirstDeliveryHasFourGiftsAndNoNode() {
        assertEquals(EnumSet.of(Gift.LOOSE_BODY, Gift.SILENT_STRIKE, Gift.BREATH, Gift.BREAK), Gift.allBuilt());
        assertEquals(Set.of(), Node.allBuilt());
    }
}
