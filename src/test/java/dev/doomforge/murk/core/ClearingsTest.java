package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.murk.core.Clearings.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ClearingsTest {
    @Test void nothingClearsNothing() {
        assertEquals(1, Clearings.NONE.left(0, 0, 0));
    }

    @Test void clearInsideAndNotOutside() {
        Clearings c = new Clearings(List.of(new Spot(10, 60, -10, 24, false)));
        assertEquals(0, c.left(10.5, 60.5, -9.5));
        assertEquals(0, c.left(10.5 + 20, 60.5, -9.5));
        assertEquals(0.5, c.left(10.5 + 24, 60.5, -9.5), 1e-9);
        assertEquals(1, c.left(10.5 + 28, 60.5, -9.5));
        assertEquals(1, c.left(10.5, 60.5 + 28, -9.5), "a ball and not a column");
    }

    @Test void theEdgeIsSmooth() {
        Clearings c = new Clearings(List.of(new Spot(0, 60, 0, 48, false)));
        for (double x = 0; x < 60; x += 0.5) {
            assertEquals(c.left(x, 60, 0), c.left(x + 1, 60, 0), 0.2);
        }
    }

    /** The index must give what looking at every one of them would. */
    @Test void theIndexMissesNone() {
        Random random = new Random(4);
        List<Spot> spots = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            spots.add(new Spot(random.nextInt(4000) - 2000, 40 + random.nextInt(50), random.nextInt(4000) - 2000,
                    new int[] {24, 48, 160}[random.nextInt(3)], false));
        }
        Clearings all = new Clearings(spots);
        List<Clearings> each = spots.stream().map(s -> new Clearings(List.of(s))).toList();
        for (int i = 0; i < 3000; i++) {
            double x = random.nextDouble() * 4400 - 2200;
            double y = 40 + random.nextDouble() * 50;
            double z = random.nextDouble() * 4400 - 2200;
            double least = each.stream().mapToDouble(c -> c.left(x, y, z)).min().orElseThrow();
            assertEquals(least, all.left(x, y, z), 1e-12);
        }
    }
}
