package dev.doomforge.grave.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MapLayoutTest {
    @Test
    void theAskedSizeAtTheTopRight() {
        MapLayout l = MapLayout.of(640, 360, MapCorner.TOP_RIGHT, 80);
        assertEquals(new MapLayout(592, 48, 40), l);
    }

    @Test
    void itGoesDownUnderTheEffectIcons() {
        for (int rows = 1; rows <= 2; rows++) {
            MapLayout l = MapLayout.of(640, 360, MapCorner.TOP_RIGHT, 80).lowered(rows, MapCorner.TOP_RIGHT);
            assertTrue(l.y() - l.radius() >= 1 + 26 * rows + 4);
        }
        assertEquals(48, MapLayout.of(640, 360, MapCorner.TOP_LEFT, 80).lowered(2, MapCorner.TOP_LEFT).y());
    }

    @Test
    void theMiddleStaysFreeOnEveryScreen() {
        for (int width = 320; width <= 1280; width += 40) {
            for (MapCorner corner : MapCorner.values()) {
                for (MapMode mode : new MapMode[] {MapMode.NORMAL, MapMode.BIG}) {
                    MapLayout l = MapLayout.of(width, 240, corner, 80 * mode.scale);
                    double toMiddle = Math.abs(l.x() - width / 2.0) - l.radius();
                    if (l.radius() > MapLayout.SMALLEST / 2.0) {
                        assertTrue(toMiddle >= (corner.top ? 91 + 3 : 91 + 29 + 3), width + " " + corner);
                    }
                    assertTrue(l.y() - l.radius() >= 0 && l.y() + l.radius() <= 240);
                }
            }
        }
    }

    @Test
    void whatIsWrittenInTheMiddleStopsBeforeIt() {
        MapLayout right = MapLayout.of(427, 240, MapCorner.TOP_RIGHT, 80);
        double half = right.besides(213, 40, 92);
        assertEquals(right.x() - right.radius() - MapLayout.MARGIN, 213 + half);
        assertEquals(half, MapLayout.of(427, 240, MapCorner.TOP_LEFT, 80).besides(214, 40, 92));
        assertEquals(Double.POSITIVE_INFINITY, right.besides(213, 100, 140), "under it there is all the room");
        assertEquals(Double.POSITIVE_INFINITY, MapLayout.of(427, 240, MapCorner.BOTTOM_LEFT, 80).besides(213, 40, 92));
    }

    @Test
    void theKeyGoesAround() {
        assertEquals(MapMode.BIG, MapMode.NORMAL.next());
        assertEquals(MapMode.OFF, MapMode.BIG.next());
        assertEquals(MapMode.NORMAL, MapMode.OFF.next());
    }
}
