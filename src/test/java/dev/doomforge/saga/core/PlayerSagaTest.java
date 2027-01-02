package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.saga.core.Skills.Chosen;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PlayerSagaTest {
    /** Somebody with something in every section. */
    private static PlayerSaga lived() {
        return PlayerSaga.begin(false)
                .story(s -> s.seeing("smoke").seeing("bridge").mission("three_lamps", 2).reaching(3).givingSeal())
                .skills(s -> s.with(List.of(Gift.BREAK, Gift.LOOSE_BODY)).with(Node.RECOIL).awakened(2)
                        .choosing(Chosen.NONE.spells("BOLT", "AEGIS").calling("oren").strikingAs("knight")))
                .lessons(l -> l.offering("1").offering("2").finishing("1").leaving("2", 1).using(Set.of("dash")).dying("minecraft:zombie"))
                .page(Section.FOLK, p -> p.with("zarza", 3))
                .page(Section.DEATHS, p -> p.with("causes", List.of("fall", "gorm")))
                .page(Section.TRAVEL, p -> p.with("ember", "carried"));
    }

    @Test
    void whatIsWrittenIsRead() {
        PlayerSaga now = PlayerSaga.read(lived().write());
        assertEquals(lived(), now);
        assertEquals(Set.of(Gift.LOOSE_BODY, Gift.BREAK), now.skills().gifts());
        assertTrue(now.skills().has(Node.RECOIL));
        assertEquals(2, now.skills().grade());
        assertEquals(new Chosen("BOLT", "AEGIS", "oren", "knight"), now.skills().chosen());
        assertEquals(3, now.story().chapter());
        assertFalse(now.story().late());
        assertTrue(now.story().seen("smoke") && now.story().seen("bridge") && now.story().sealGiven());
        assertEquals(2, now.story().mission("three_lamps"));
        assertEquals(-1, now.story().mission("another"));
        assertEquals(Map.of("2", 1), now.lessons().steps());
        assertEquals("carried", now.page(Section.TRAVEL).text("ember"));
    }

    @Test
    void writingAgainChangesNothing() {
        Page once = lived().write();
        assertEquals(once, PlayerSaga.read(once).write());
        assertEquals(once, PlayerSaga.read(PlayerSaga.read(once).write()).write());
        Page fresh = PlayerSaga.begin(true).write();
        assertEquals(fresh, PlayerSaga.read(fresh).write());
        assertTrue(PlayerSaga.read(fresh).story().late());
        assertFalse(PlayerSaga.read(PlayerSaga.begin(false).write()).story().late());
    }

    @ParameterizedTest
    @EnumSource(Section.class)
    void aMissingSectionTakesNoOther(Section gone) {
        onlyOneIsLost(gone, lived().write().without(gone.id()));
    }

    @ParameterizedTest
    @EnumSource(Section.class)
    void norDoesADamagedOne(Section broken) {
        Page whole = lived().write();
        onlyOneIsLost(broken, whole.with(broken.id(), 7));
        onlyOneIsLost(broken, whole.with(broken.id(), "?"));
        onlyOneIsLost(broken, whole.with(broken.id(), List.of("LOOSE_BODY")));
        assertEquals(List.of(broken), PlayerSaga.damaged(whole.with(broken.id(), 7)));
        assertEquals(List.of(), PlayerSaga.damaged(whole.without(broken.id())), "a missing one is not damaged");
    }

    private static void onlyOneIsLost(Section lost, Page whole) {
        PlayerSaga before = lived();
        PlayerSaga now = PlayerSaga.read(whole);
        // Whoever lost what they had been given, or how, gets it again at the forges.
        assertEquals(lost == Section.GIFTS || lost == Section.STORY, now.story().late());
        assertEquals(lost == Section.STORY ? Set.of() : before.story().scenes(), now.story().scenes());
        assertEquals(lost == Section.STORY ? 1 : 3, now.story().chapter());
        assertEquals(lost == Section.GIFTS ? Skills.NONE : before.skills(), now.skills());
        assertEquals(lost == Section.LESSONS ? Lessons.NONE : before.lessons(), now.lessons());
        for (Section page : List.of(Section.FOLK, Section.DEATHS, Section.TRAVEL)) {
            assertEquals(lost == page ? Page.EMPTY : before.page(page), now.page(page));
        }
        // And from then on it is whole.
        assertEquals(now, PlayerSaga.read(now.write()));
    }

    @Test
    void damageInsideASectionTakesOnlyWhatItTouches() {
        Page whole = lived().write();
        Page story = whole.page("story").orElseThrow().with("chapter", "three").with("scenes_seen", 4)
                .with("missions", List.of("x"));
        PlayerSaga now = PlayerSaga.read(whole.with("story", story));
        assertEquals(1, now.story().chapter());
        assertEquals(Set.of(), now.story().scenes());
        assertEquals(Map.of(), now.story().missions());
        assertTrue(now.story().sealGiven());
        assertFalse(now.story().late());
        assertEquals(lived().skills(), now.skills());

        Page gifts = whole.page("gifts").orElseThrow();
        PlayerSaga listLost = PlayerSaga.read(whole.with("gifts", gifts.with("gifts", 1)));
        assertTrue(listLost.story().late(), "the gifts are what comes back at the forges");
        assertTrue(listLost.skills().has(Node.RECOIL));
        assertEquals(2, listLost.skills().grade());
    }

    @Test
    void valuesOutOfRangeAreBroughtBack() {
        Page whole = lived().write();
        whole = whole.with("story", whole.page("story").orElseThrow().with("chapter", 90));
        whole = whole.with("gifts", whole.page("gifts").orElseThrow().with("grade", -4));
        assertEquals(Story.LAST, PlayerSaga.read(whole).story().chapter());
        assertEquals(0, PlayerSaga.read(whole).skills().grade());
    }

    @Test
    void whatALaterVersionWroteIsKept() {
        Page whole = lived().write().with("version", 9).with("dreams", Page.EMPTY.with("count", 3));
        Page gifts = whole.page("gifts").orElseThrow();
        whole = whole.with("gifts", gifts.with("gifts", List.of("BREAK", "FLYING")).with("nodes", List.of("SWIMMING"))
                .with("colour", "white"));
        whole = whole.with("story", whole.page("story").orElseThrow().with("mood", 2));
        Page now = PlayerSaga.read(whole).skills(s -> s.with(List.of(Gift.BREATH))).story(s -> s.seeing("roof")).write();
        assertEquals(9, now.number("version", 0));
        assertEquals(3, now.page("dreams").orElseThrow().number("count", 0));
        assertEquals(List.of("BREATH", "BREAK", "FLYING"), now.page("gifts").orElseThrow().names("gifts"));
        assertEquals(List.of("SWIMMING"), now.page("gifts").orElseThrow().names("nodes"));
        assertEquals("white", now.page("gifts").orElseThrow().text("colour"));
        assertEquals(2, now.page("story").orElseThrow().number("mood", 0));
    }

    @Test
    void theFirstMeetingIsNotNobody() {
        assertFalse(PlayerSaga.NONE.open());
        assertTrue(PlayerSaga.begin(false).open());
        assertTrue(PlayerSaga.read(Page.EMPTY).open());
        assertTrue(PlayerSaga.read(Page.EMPTY).story().late(), "a record with nothing in it is one that lost everything");
        assertEquals(Set.of(), PlayerSaga.begin(true).skills().gifts(), "what they missed comes at the forges, not at once");
    }

    @Test
    void ownersOfAPageCannotReachTheOthers() {
        assertThrows(IllegalArgumentException.class, () -> lived().page(Section.GIFTS, p -> Page.EMPTY));
    }

    @Test
    void lessonsWaitUntilDoneOrSkipped() {
        assertTrue(Lessons.NONE.caughtUp());
        Lessons one = Lessons.NONE.offering("2");
        assertFalse(one.caughtUp());
        assertTrue(one.skipping("2").caughtUp());
        assertTrue(one.finishing("2").caughtUp());
        assertFalse(one.leaving("2", 1).caughtUp());
        assertEquals(Map.of(), one.leaving("2", 1).finishing("2").steps());
        assertTrue(one.withdrawing().caughtUp());
        assertEquals(Map.of("2", 2), one.withdrawing().offering("2").times(), "and it is known that they were asked");
        assertEquals(Set.of("2"), one.finishing("2").withdrawing().offered());
    }

    @Test
    void nodesSleepWithoutWhatTheyJoin() {
        assertTrue(Node.BURNING_BREAK.awake(a -> true, g -> true));
        assertFalse(Node.BURNING_BREAK.awake(a -> false, g -> true));
        assertFalse(Node.BURNING_BREAK.awake(a -> true, g -> false));
        for (Node node : Node.values()) {
            assertFalse(node.awake(a -> false, g -> false), node + " joins nothing");
            assertTrue(node.gifts().stream().allMatch(g -> g.delivery() <= node.delivery()), node + " could never be awake");
        }
    }
}
