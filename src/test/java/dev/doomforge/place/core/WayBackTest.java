package dev.doomforge.place.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.saga.core.Page;
import dev.doomforge.saga.core.PlayerSaga;
import dev.doomforge.saga.core.Section;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WayBackTest {
    private static final WayBack HOME = new WayBack("minecraft:overworld", 12.3, 63.9375, -4000.0625, -181.5F, 12.25F);

    @Test
    void comesBackFromTheDiskToTheLastDecimal() {
        assertEquals(Optional.of(HOME), WayBack.read(HOME.write()));
        WayBack far = new WayBack("other:place", 1.0E-9, 1.0E7 / 3, -2.9999999E7, 0, -90);
        assertEquals(Optional.of(far), WayBack.read(far.write()));
    }

    @Test
    void whatCannotBeReadIsNone() {
        for (String text : new String[] {"", " ", "minecraft:overworld", "minecraft:overworld 1 2 3", "minecraft:overworld 1 2 x 0 0",
                " 1 2 3 0 0", "minecraft:overworld NaN 2 3 0 0", "minecraft:overworld 1 Infinity 3 0 0", HOME.write() + " 1"}) {
            assertEquals(Optional.empty(), WayBack.read(text), text);
        }
        assertEquals(Optional.empty(), WayBack.from(Page.EMPTY, PlaceId.SMALL_ANVIL));
        assertEquals(Optional.empty(), WayBack.from(Page.EMPTY.with("back", 3), PlaceId.SMALL_ANVIL));
    }

    /** Through the whole record of the player, beside what others keep on the same page. */
    @Test
    void isKeptInTheRecordOfThePlayer() {
        PlayerSaga in = PlayerSaga.begin(false).page(Section.TRAVEL, page -> page.with("ember", "lit"))
                .page(Section.TRAVEL, page -> HOME.to(page, PlaceId.SMALL_ANVIL));
        PlayerSaga read = PlayerSaga.read(in.write());
        assertEquals(Optional.of(HOME), WayBack.from(read.page(Section.TRAVEL), PlaceId.SMALL_ANVIL));
        PlayerSaga out = read.page(Section.TRAVEL, page -> WayBack.forget(page, PlaceId.SMALL_ANVIL));
        assertTrue(WayBack.from(out.page(Section.TRAVEL), PlaceId.SMALL_ANVIL).isEmpty());
        assertEquals("lit", out.page(Section.TRAVEL).text("ember"));
        assertEquals(Page.EMPTY, WayBack.forget(Page.EMPTY, PlaceId.SMALL_ANVIL));
    }
}
