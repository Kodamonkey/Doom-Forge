package dev.doomforge.place.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.saga.core.Page;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LeftThingsTest {
    private static final Page TRAVEL = new WayBack("minecraft:overworld", 1, 2, 3, 4, 5).to(Page.EMPTY, PlaceId.SMALL_ANVIL);
    private static final Page SWORD = Page.EMPTY.with("id", "minecraft:iron_sword");
    private static final Page BREAD = Page.EMPTY.with("id", "minecraft:bread").with("count", 5);

    @Test
    void whatIsLeftTwiceIsAllThereInItsOrder() {
        Page once = LeftThings.and(TRAVEL, List.of(SWORD, BREAD));
        assertEquals(List.of(SWORD, BREAD, SWORD), LeftThings.of(LeftThings.and(once, List.of(SWORD))));
    }

    @Test
    void onceGivenNothingOfItStays() {
        assertEquals(TRAVEL, LeftThings.only(LeftThings.and(TRAVEL, List.of(SWORD)), List.of()));
        assertEquals(List.of(), LeftThings.of(TRAVEL));
    }

    @Test
    void whatCannotBeGivenYetCanWait() {
        assertEquals(List.of(BREAD), LeftThings.of(LeftThings.only(LeftThings.and(TRAVEL, List.of(SWORD, BREAD)), List.of(BREAD))));
    }

    @Test
    void whatIsDamagedTakesNothingWithIt() {
        assertEquals(List.of(SWORD), LeftThings.of(TRAVEL.with("left", new Page(Map.of("0", 7, "1", SWORD)))));
        assertEquals(List.of(), LeftThings.of(TRAVEL.with("left", 3)));
    }
}
