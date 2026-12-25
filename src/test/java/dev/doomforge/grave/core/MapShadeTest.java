package dev.doomforge.grave.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MapShadeTest {
    private static final int GRASS = 0x7FB238;

    private static int light(int rgb) {
        return (rgb >> 16 & 0xFF) + (rgb >> 8 & 0xFF) + (rgb & 0xFF);
    }

    @Test
    void slopesShow() {
        int flat = MapShade.land(GRASS, 70, 70, 70);
        assertTrue(light(MapShade.land(GRASS, 71, 70, 70)) > light(flat));
        assertTrue(light(MapShade.land(GRASS, 69, 70, 70)) < light(flat));
        assertEquals(MapShade.land(GRASS, 90, 70, 70), MapShade.land(GRASS, 200, 70, 70));
    }

    @Test
    void deepWaterIsDarker() {
        assertTrue(light(MapShade.water(8)) < light(MapShade.water(1)));
        assertEquals(MapShade.water(9), MapShade.water(60));
    }

    @Test
    void theMurkTintsAndTurnsGolden() {
        int ground = MapShade.land(GRASS, 70, 70, 70);
        assertEquals(ground, MapShade.murk(ground, 0, false));
        int violet = MapShade.murk(ground, 1, false);
        assertTrue((violet & 0xFF) > (violet >> 8 & 0xFF), Integer.toHexString(violet));
        int gold = MapShade.murk(ground, 1, true);
        assertTrue((gold >> 16 & 0xFF) > (gold & 0xFF) + 60, Integer.toHexString(gold));
    }
}
