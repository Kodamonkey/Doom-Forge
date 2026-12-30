package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.saga.core.Act.Kind;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ActLogTest {
    private final ActLog log = new ActLog();

    private void did(Kind kind, long tick, boolean useful, Integer... whom) {
        log.add(new Act(kind, tick, List.of(whom), useful, false), tick);
    }

    @Test
    void nobodyHasAFavouriteAtFirst() {
        assertEquals(Optional.empty(), log.favourite(0));
        did(Kind.CHAIN, 10, false, 1);
        assertEquals(Optional.empty(), log.favourite(10));
    }

    @Test
    void theOneThatServedTheMostTimes() {
        for (int i = 0; i < 9; i++) {
            did(Kind.CHAIN, i, false);
        }
        did(Kind.CHAIN, 20, true, 1);
        did(Kind.DASH, 30, true, 1);
        did(Kind.DASH, 40, true, 1);
        assertEquals(Optional.of(Kind.DASH), log.favourite(50));
    }

    @Test
    void fiveAtOnceCountOnce() {
        did(Kind.SLIDE, 10, true, 1, 2, 3, 4, 5);
        did(Kind.PARRY, 20, true, 1);
        did(Kind.PARRY, 30, true, 1);
        assertEquals(Optional.of(Kind.PARRY), log.favourite(30));
    }

    @Test
    void onlyTheLastSixThousandTicksCount() {
        did(Kind.PLUNGE, 100, true, 1);
        did(Kind.PLUNGE, 101, true, 1);
        did(Kind.BOLT, 3000, true, 1);
        assertEquals(Optional.of(Kind.PLUNGE), log.favourite(6100));
        assertEquals(Optional.of(Kind.BOLT), log.favourite(6101)); // One each, and this one is newer.
        assertEquals(Optional.of(Kind.BOLT), log.favourite(9000));
        assertEquals(Optional.empty(), log.favourite(9001));
    }

    @Test
    void ofTwoAlikeTheLatest() {
        did(Kind.BOLT, 10, true, 1);
        did(Kind.ROLL, 20, true, 1);
        assertEquals(Optional.of(Kind.ROLL), log.favourite(20));
        did(Kind.BOLT, 30, true, 1);
        did(Kind.ROLL, 25, true, 1); // Told late: it happened before.
        assertEquals(Optional.of(Kind.BOLT), log.favourite(30));
    }

    @Test
    void whatIsTooOldIsNotKept() {
        for (int i = 0; i < 20_000; i += 5) {
            did(Kind.CHAIN, i, true, 1);
        }
        assertEquals(1201, log.size());
    }
}
