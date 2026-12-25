package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class MurkFieldTest {
    private static final double INSIDE = 0.5;

    private static MurkField field(long seed) {
        return new MurkField(MurkField.seedOf(seed), FieldShape.defaults(), 100, -40);
    }

    @Test void coversAboutAQuarterOfTheMap() {
        double all = 0;
        for (long seed = 0; seed < 8; seed++) {
            MurkField f = field(seed);
            int in = 0;
            int n = 0;
            for (int x = -12000; x < 12000; x += 97) {
                for (int z = -12000; z < 12000; z += 97) {
                    in += f.cover(x, z) >= INSIDE ? 1 : 0;
                    n++;
                }
            }
            double share = (double) in / n;
            assertTrue(share > 0.19 && share < 0.31, "seed " + seed + ": " + share);
            all += share / 8;
        }
        assertEquals(0.25, all, 0.02);
    }

    @Test void aWorldCanAskForMoreOrNone() {
        MurkField half = new MurkField(1, new FieldShape(0.5, 0, 45, 82), 0, 0);
        MurkField none = new MurkField(1, new FieldShape(0, 0, 45, 82), 0, 0);
        int in = 0;
        int n = 0;
        for (int x = -12000; x < 12000; x += 131) {
            for (int z = -12000; z < 12000; z += 131) {
                in += half.cover(x, z) >= INSIDE ? 1 : 0;
                n++;
                assertEquals(0, none.cover(x, z));
            }
        }
        assertEquals(0.5, (double) in / n, 0.05);
    }

    @Test void nothingNearTheSpawn() {
        for (long seed = 0; seed < 300; seed++) {
            MurkField f = field(seed);
            for (int r = 0; r < 250; r += 7) {
                for (int a = 0; a < 360; a += 15) {
                    double x = 100 + r * Math.cos(Math.toRadians(a));
                    double z = -40 + r * Math.sin(Math.toRadians(a));
                    assertEquals(0, f.at(x, 64, z), "seed " + seed + " at " + r);
                }
            }
        }
    }

    @Test void livesBetweenItsHeights() {
        MurkField f = field(5);
        double highest = 0;
        for (int x = -3000; x < 3000; x += 37) {
            for (int z = -3000; z < 3000; z += 37) {
                assertEquals(0, f.at(x, 45, z));
                assertEquals(0, f.at(x, 20, z));
                assertEquals(0, f.at(x, 87, z));
                for (int y = 70; y < 90; y++) {
                    if (f.at(x, y, z) >= INSIDE) {
                        highest = Math.max(highest, y);
                    }
                }
            }
        }
        assertTrue(highest >= 76 && highest <= 86, "highest " + highest);
    }

    @Test void neverJumps() {
        Random random = new Random(3);
        for (long seed = 0; seed < 20; seed++) {
            MurkField f = field(seed);
            for (int i = 0; i < 20000; i++) {
                double x = random.nextDouble() * 8000 - 4000;
                double y = 40 + random.nextDouble() * 50;
                double z = random.nextDouble() * 8000 - 4000;
                double here = f.at(x, y, z);
                assertTrue(here >= 0 && here <= 1);
                assertEquals(here, f.at(x + 1, y, z), 0.35);
                assertEquals(here, f.at(x, y, z + 1), 0.35);
                assertEquals(here, f.at(x, y + 1, z), 0.25);
            }
        }
    }

    @Test void blotchesAreLarge() {
        // Walking in a straight line, how long each stretch of fog is.
        MurkField f = field(11);
        int stretches = 0;
        int blocks = 0;
        boolean before = false;
        for (int line = 0; line < 40; line++) {
            for (int x = -8000; x < 8000; x += 4) {
                boolean in = f.cover(x, line * 400 - 8000) >= INSIDE;
                blocks += in ? 4 : 0;
                stretches += in && !before ? 1 : 0;
                before = in;
            }
        }
        int mean = blocks / stretches;
        assertTrue(mean > 120 && mean < 500, "mean stretch " + mean);
    }

    @Test void twoSidesAgree() {
        MurkField server = field(77);
        MurkField client = new MurkField(server.seed(), server.shape(), server.spawnX(), server.spawnZ());
        for (int i = 0; i < 5000; i++) {
            assertEquals(server.at(i * 3.7, 60, i * -2.3), client.at(i * 3.7, 60, i * -2.3));
        }
    }

    @Test void theSeedOfTheWorldIsNotSent() {
        assertNotEquals(1234, MurkField.seedOf(1234));
        assertNotEquals(MurkField.seedOf(1), MurkField.seedOf(2));
        assertEquals(MurkField.seedOf(9), MurkField.seedOf(9));
    }

    @Test void aBlotchByHand() {
        Blotch b = new Blotch(0, 0, 40, -80, -40);
        assertEquals(1, b.at(0, -57, 0), 1e-9);
        assertEquals(0.5, b.cover(40, 0), 1e-9);
        assertEquals(0, b.at(60, -57, 0));
        assertEquals(0, b.at(0, -39, 0));
    }
}
