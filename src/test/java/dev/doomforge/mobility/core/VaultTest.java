package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VaultTest {
    private static final Dir AHEAD = new Dir(0, 1);

    private static Blocks floor() {
        return new Blocks().fill(-3, -1, -3, 3, -1, 8);
    }

    private static Vault look(Solids blocks, double z) {
        return Vault.look(blocks, 0.5, 0, z, AHEAD);
    }

    /** What is this tall and this deep, from z = 1. */
    private static Blocks thing(double tall, double deep) {
        return floor().part(-3, 0, 1, 4, tall, 1 + deep, true);
    }

    @ParameterizedTest
    @CsvSource({"0.5,false", "0.6,false", "0.7,true", "1,true", "1.5,true", "1.6,false", "2,false"})
    void howTall(double tall, boolean passes) {
        assertEquals(passes, look(thing(tall, 1), 0.3) != null);
    }
    @ParameterizedTest
    @CsvSource({"0.7,true", "0.3,true", "-0.45,true", "-0.6,false"})
    void howNear(double z, boolean passes) {
        assertEquals(passes, look(thing(1, 1), z) != null);
    }
    @Test void aNarrowOneIsLeftBehindAndOnADeepOneTheyStay() {
        assertTrue(look(thing(1, 0.25), 0.3).over());
        assertTrue(look(thing(1, 1), 0.3).over());
        assertFalse(look(thing(1, 2), 0.3).over());
    }
    @Test void withoutRoomItIsAJump() {
        assertNull(look(thing(1, 1).fill(-3, 0, 2, 3, 2, 2), 0.3), "a wall right behind");
        assertNull(look(thing(1, 3).fill(-3, 2, 1, 3, 2, 3), 0.3), "a ceiling");
        assertNull(look(thing(1, 1).fill(-3, 2, 0, 3, 2, 0), 0.3), "a ceiling before it");
    }
    @Test void nobodyIsThrownIntoAPit() {
        Blocks brink = new Blocks().fill(-3, -1, -3, 3, -1, 1).part(-3, 0, 1, 4, 1, 2, true);
        assertNull(look(brink, 0.3));
        assertNotNull(look(brink.fill(-3, -4, 2, 3, -4, 8), 0.3), "three blocks down there is floor");
    }
    @Test void aFenceIsPassedToo() {
        assertTrue(look(floor().part(-3, 0, 1.375, 4, 1.5, 1.625, false), 0.3).over());
    }
    @Test void aSlantedRunSeesTheSameWall() {
        Dir slant = new Dir(Math.sin(0.5), Math.cos(0.5));
        assertNotNull(Vault.look(thing(1, 1), 0.5, 0, 0.5, slant));
    }

    /** Runs it against the blocks, up first and then ahead, as Minecraft moves a body. */
    private static double[] run(Blocks blocks, double z) {
        Vault vault = look(blocks, z);
        assertNotNull(vault);
        double y = 0;
        double v = 0;
        double from = z;
        for (int age = 0; age < Vault.TICKS; age++) {
            double up = vault.rise(y, z - from);
            v = Double.isNaN(up) ? (v - 0.08) * 0.98 : up;
            double feet = y + v;
            y = v < 0 && !free(blocks, z, feet) ? floorUnder(blocks, z, y) : feet;
            if (free(blocks, z + Vault.SPEED, y)) z += Vault.SPEED;
        }
        return new double[] {y, z};
    }
    private static boolean free(Blocks blocks, double z, double y) {
        return blocks.in(0.2, y + 1e-6, z - 0.3, 0.8, y + 1.8, z + 0.3).isEmpty();
    }
    private static double floorUnder(Blocks blocks, double z, double y) {
        return blocks.in(0.2, y - 1, z - 0.3, 0.8, y, z + 0.3).stream().mapToDouble(Solids.Solid::y1).max().orElse(y);
    }

    @ParameterizedTest
    @CsvSource({"1,1,0.7", "1,1,0.3", "1,1,-0.4", "1.5,1,0.7", "1.5,1,0.1", "1,0.25,0.6"})
    void eightTicksArePlentyToGetPastIt(double tall, double deep, double z) {
        assertTrue(run(thing(tall, deep), z)[1] - 0.3 >= 1 + deep - 0.05, "z " + run(thing(tall, deep), z)[1]);
    }
    @ParameterizedTest @CsvSource({"1,0.7", "1,-0.4", "1.5,0.7", "1.5,-0.4"})
    void onADeepOneTheyEndOnTop(double tall, double z) {
        double[] at = run(thing(tall, 5), z);
        assertEquals(tall, at[0], 0.1);
        assertTrue(at[1] >= 1);
    }
}
