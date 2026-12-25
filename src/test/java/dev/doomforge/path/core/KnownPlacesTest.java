package dev.doomforge.path.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.path.core.KnownPlaces.Known;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class KnownPlacesTest {
    private static Known at(int x, boolean cleared) {
        return new Known(PlaceKind.TOWER, x, 64, 0, cleared);
    }

    @Test
    void thePlaceIsKeptOnce() {
        KnownPlaces one = KnownPlaces.NONE.with(at(1, false));
        assertSame(one, one.with(at(1, true)));
        assertEquals(2, one.with(at(2, false)).all().size());
        assertEquals(1, new KnownPlaces(List.of(at(1, false), at(1, false))).all().size());
    }

    @Test
    void lookingAgainOnlyChangesWhatChanged() {
        KnownPlaces two = KnownPlaces.NONE.with(at(1, false)).with(at(2, false));
        assertSame(two, two.look(p -> false));
        KnownPlaces after = two.look(p -> p.x() == 2);
        assertFalse(after.all().get(0).cleared());
        assertTrue(after.all().get(1).cleared());
    }

    @Test
    void theClearedGoFirstWhenThereAreTooMany() {
        List<Known> many = new ArrayList<>();
        for (int i = 0; i < KnownPlaces.MOST; i++) many.add(at(i, i == 5));
        KnownPlaces full = new KnownPlaces(many).with(at(-1, false));
        assertEquals(KnownPlaces.MOST, full.all().size());
        assertTrue(full.all().stream().noneMatch(p -> p.x() == 5));
        KnownPlaces next = full.with(at(-2, false));
        assertTrue(next.all().stream().noneMatch(p -> p.x() == 0));
        assertTrue(next.all().contains(at(-2, false)));
    }
}
