package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WorldSagaTest {
    private static final Spot BRIDGE = new Spot("minecraft:overworld", -88, 63, 376);

    private static WorldSaga lived() {
        return WorldSaga.NEW.reaching(4).seeing("smoke").choosing(Choice.KESHNA, "raised")
                .choosing(Choice.CALAMO_NAME, "Ada").placing(Site.BRIDGE, BRIDGE);
    }

    @Test
    void whatIsWrittenIsRead() {
        WorldSaga now = WorldSaga.read(lived().write());
        assertEquals(lived(), now);
        assertEquals(lived().write(), now.write());
        assertEquals(4, now.chapter(false));
        assertTrue(now.seen("smoke"));
        assertFalse(now.seen("bridge"));
        assertEquals(Optional.of("raised"), now.choice(Choice.KESHNA));
        assertEquals(Optional.of("Ada"), now.choice(Choice.CALAMO_NAME));
        assertEquals(Optional.empty(), now.choice(Choice.TOVREL));
        assertEquals(Optional.of(BRIDGE), now.site(Site.BRIDGE));
        assertEquals(Optional.empty(), now.site(Site.FORGE));
    }

    @Test
    void theGoldenFogSaysThatTheFirstChapterIsOver() {
        assertEquals(1, WorldSaga.NEW.chapter(false));
        assertEquals(2, WorldSaga.NEW.chapter(true));
        assertEquals(4, lived().chapter(true));
    }

    @Test
    void chaptersNeverGoBackNorBeyondTheLast() {
        assertEquals(4, lived().reaching(2).chapter(false));
        assertEquals(7, lived().reaching(30).chapter(false));
    }

    @Test
    void whatWasDecidedIsForEver() {
        assertEquals(Optional.of("raised"), lived().choosing(Choice.KESHNA, "dropped").choice(Choice.KESHNA));
        assertThrows(IllegalArgumentException.class, () -> lived().choosing(Choice.TOVREL, "slept"));
        assertThrows(IllegalArgumentException.class, () -> lived().choosing(Choice.CALAMO_NAME, ""));
    }

    @Test
    void eachThingIsDamagedAlone() {
        Page whole = lived().write();
        for (String name : List.of("chapter", "scenes", "keshna", "calamo_name", "bridge")) {
            for (Page damaged : List.of(whole.without(name), whole.with(name, Page.EMPTY), whole.with(name, "x y"))) {
                WorldSaga now = WorldSaga.read(damaged);
                assertEquals(name.equals("chapter") ? 1 : 4, now.chapter(false), name);
                assertEquals(!name.equals("scenes"), now.seen("smoke"), name);
                assertEquals(!name.equals("bridge"), now.site(Site.BRIDGE).isPresent(), name);
                if (!name.equals("keshna")) {
                    assertEquals(Optional.of("raised"), now.choice(Choice.KESHNA), name);
                }
                if (!name.equals("calamo_name")) {
                    assertEquals(Optional.of("Ada"), now.choice(Choice.CALAMO_NAME), name);
                }
            }
        }
        assertEquals(WorldSaga.NEW, WorldSaga.read(Page.EMPTY));
    }

    @Test
    void whatALaterVersionWroteIsKept() {
        Page now = WorldSaga.read(lived().write().with("version", 5).with("moon", "white").with("tovrel", "sang"))
                .seeing("roof").write();
        assertEquals(5, now.number("version", 0));
        assertEquals("white", now.text("moon"));
        assertEquals("sang", now.text("tovrel"));
    }

    @Test
    void aSpotThatMakesNoSenseIsNone() {
        assertEquals(Optional.of(BRIDGE), Spot.read(BRIDGE.write()));
        for (String text : List.of("", "a", "a 1 2", "a 1 2 x", "a 1 2 3 4", " 1 2 3", "a 1 2 99999999999")) {
            assertEquals(Optional.empty(), Spot.read(text), text);
        }
    }
}
