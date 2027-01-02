package dev.doomforge.camp.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.saga.core.Page;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CampLogTest {
    private static final long DAY = 24000;
    private static final long ONE = 11;
    private static final long TWO = -22;

    private static CampLog held() {
        CampLog log = CampLog.NEW.looks(Set.of(ONE), 1000, 1000).holds(ONE);
        List<Held.Holder> five = List.of(Held.Holder.of(Post.Duty.GATE), Held.Holder.of(Post.Duty.WALL), Held.Holder.of(Post.Duty.YARD),
                Held.Holder.of(Post.Duty.TOWER), Held.Holder.of(Post.Duty.COMMAND));
        return log.with(log.held().orElseThrow().settled(77, 3, five, List.of(new Held.Put(5, Own.Thing.BELL))));
    }

    private static CampLog fall(CampLog log, boolean... unseen) {
        for (int i = 0; i < unseen.length; i++) {
            log = log.with(log.held().orElseThrow().fell(i, unseen[i]));
        }
        return log;
    }

    // When.

    @Test
    void anOldWorldIsHeldAtTheNextDawn() {
        CampLog log = CampLog.NEW.looks(Set.of(ONE), 3 * DAY + 5000, 999);
        assertFalse(log.due(Set.of(ONE), 4 * DAY - 1, 999 + 18999));
        assertTrue(log.due(Set.of(ONE), 4 * DAY, 999 + 19000));
        assertTrue(log.due(Set.of(ONE), 4 * DAY, 1200), "they slept");
        assertTrue(log.due(Set.of(ONE), 3 * DAY + 5000, 999 + 19000), "a world whose sun stands still");
    }

    @Test
    void aDayAfterItsGuardianFalls() {
        CampLog log = CampLog.NEW.looks(Set.of(), 100, 100);
        assertFalse(log.due(Set.of(), 9 * DAY, 9 * DAY));
        log = log.looks(Set.of(ONE), 5000, 5000);
        assertFalse(log.due(Set.of(ONE), 5000 + DAY - 1, 5000 + DAY - 1));
        assertTrue(log.due(Set.of(ONE), 5000 + DAY, 5000 + DAY));
        assertEquals(log, log.looks(Set.of(ONE), 9000, 9000), "looking again changes nothing");
    }

    @Test
    void theNextOneThreeDaysAfterThisOne() {
        CampLog log = fall(held(), true, true, true, true, true).over(20000, 20000);
        assertEquals(Optional.empty(), log.held());
        assertFalse(log.due(Set.of(ONE), 20000 + 9 * DAY, 20000 + 9 * DAY), "a beaten one never again");
        log = log.looks(Set.of(ONE, TWO), 21000, 21000);
        assertFalse(log.due(Set.of(ONE, TWO), 20000 + 3 * DAY - 1, 20000 + 3 * DAY - 1));
        assertTrue(log.due(Set.of(ONE, TWO), 20000 + 3 * DAY, 20000 + 3 * DAY));
        assertEquals(Set.of(TWO), log.free(Set.of(ONE, TWO)));
    }

    @Test
    void oneFallenLongAfterwardsHasItsDayToo() {
        CampLog log = fall(held(), true, true, true, true, true).over(0, 0).looks(Set.of(ONE), 50 * DAY, 50 * DAY);
        log = log.looks(Set.of(ONE, TWO), 50 * DAY, 50 * DAY);
        assertFalse(log.due(Set.of(ONE, TWO), 51 * DAY - 1, 51 * DAY - 1));
        assertTrue(log.due(Set.of(ONE, TWO), 51 * DAY, 51 * DAY));
    }

    @Test
    void whereSomebodyLivesByThenTheyDoNotGo() {
        CampLog log = CampLog.NEW.looks(Set.of(ONE), 1000, 1000).holds(ONE).spares();
        assertEquals(Optional.empty(), log.held());
        assertTrue(log.due(Set.of(ONE), DAY, DAY), "nothing to wait for: another one, or this one once nobody does");
        assertEquals(Set.of(ONE), log.free(Set.of(ONE)));
        assertFalse(log.over().containsKey(ONE), "nobody has beaten it");
    }

    @Test
    void neverTwoAtOnce() {
        assertFalse(held().due(Set.of(ONE, TWO), 99 * DAY, 99 * DAY));
        assertEquals(ONE, held().looks(Set.of(ONE, TWO), 99 * DAY, 99 * DAY).held().orElseThrow().at());
    }

    // How.

    @Test
    void howItWasBeaten() {
        assertEquals(Optional.of(Outcome.SHADOW), fall(held(), true, true, true, true, true).held().orElseThrow().outcome());
        assertEquals(Optional.of(Outcome.FRONT), fall(held(), false, false, false, false, false).held().orElseThrow().outcome());
        assertEquals(Optional.of(Outcome.MIXED), fall(held(), true, true, false, true, true).held().orElseThrow().outcome());
        assertEquals(Outcome.SHADOW, fall(held(), true, true, true, true, true).over(0, 0).outcome(ONE).orElseThrow());
    }

    @Test
    void notWhileSomebodyStands() {
        Held held = fall(held(), true, true, true, true).held().orElseThrow();
        assertFalse(held.finished());
        assertEquals(Optional.empty(), held.outcome());
    }

    @Test
    void whoeverComesToTheBellHasToFallToo() {
        CampLog log = held();
        log = log.with(log.held().orElseThrow().rang(3));
        assertEquals(8, log.held().orElseThrow().holders().size());
        assertFalse(fall(log, true, true, true, true, true).held().orElseThrow().finished());
        Held all = fall(log, true, true, true, true, true, true, true, true).held().orElseThrow();
        assertEquals(Optional.of(Outcome.MIXED), all.outcome(), "a bell is no silence");
        assertEquals(8, all.rang(3).holders().size(), "once");
    }

    @Test
    void anEmptyPostIsNotMissed() {
        Held held = held().held().orElseThrow().emptied(1).fell(0, true).fell(2, true).fell(3, true).fell(4, true);
        assertEquals(Optional.of(Outcome.SHADOW), held.outcome());
    }

    @Test
    void ifNobodyFindsRoomNobodyHasBeatenIt() {
        CampLog log = held();
        Held held = log.held().orElseThrow();
        for (int i = 0; i < 5; i++) {
            held = held.emptied(i);
        }
        assertTrue(held.finished());
        assertEquals(Optional.empty(), held.outcome());
        log = log.with(held).over(0, 0);
        assertEquals(Optional.empty(), log.outcome(ONE));
        assertFalse(log.due(Set.of(ONE), 9 * DAY, 9 * DAY));
    }

    @Test
    void whoeverHasFallenStaysFallen() {
        Held held = held().held().orElseThrow().fell(0, true);
        assertEquals(held, held.fell(0, false));
        assertEquals(held, held.emptied(0));
        assertEquals(held, held.hurt(0, 7));
        assertEquals(7, held.hurt(1, 7).holders().get(1).health());
    }

    @Test
    void whatSomebodyPutsInTheirPlaceIsNotTheirs() {
        CampLog log = held();
        assertEquals(log, log.claimed(6), "it is none of their places");
        assertEquals(List.of(), log.claimed(5).held().orElseThrow().own());
        assertEquals(log.held().orElseThrow().holders(), log.claimed(5).held().orElseThrow().holders());
        CampLog over = fall(held(), true, true, true, true, true).over(0, 0);
        assertEquals(List.of(), over.claimed(5).leaves());
    }

    // What is saved.

    @Test
    void comesBackFromTheDisk() {
        CampLog log = held();
        log = log.with(log.held().orElseThrow().fell(0, true).fell(3, false).hurt(1, 7.5f).rang(3).emptied(2));
        assertEquals(log, CampLog.read(log.write()));
        CampLog over = fall(held(), true, true, true, true, true).over(20000, 30000);
        assertEquals(over, CampLog.read(over.write()));
        assertEquals(List.of(new Held.Put(5, Own.Thing.BELL)), over.leaves(), "what they brought is still to be taken away");
        assertEquals(CampLog.NEW, CampLog.read(Page.EMPTY));
    }

    @Test
    void whatItDoesNotKnowStays() {
        Page later = held().write().with("later", "something");
        assertEquals("something", CampLog.read(later).looks(Set.of(TWO), 1, 1).write().text("later"));
    }

    @Test
    void whatIsDamagedIsLeftOut() {
        Page page = held().write();
        Page broken = page.with("held", page.page("held").orElseThrow().with("holders", List.of("GATE:STANDS:24.0", "nonsense", "KING:STANDS:1", "WALL:FELL_OPEN:x")));
        assertEquals(1, CampLog.read(broken).held().orElseThrow().holders().size());
        assertEquals(Optional.empty(), CampLog.read(page.with("held", Page.EMPTY.with("at", "here"))).held());
    }
}
