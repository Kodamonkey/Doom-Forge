package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Section 8 of Part 2: how high somebody gets, told by the fall of Minecraft and the search. */
class LedgeHeightsTest {
    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;
    private static final double JUMP = 0.42;

    /** Jumps from the foot of a wall this tall, with these other impulses at the top of each one before. */
    private static boolean reaches(double wall, double... more) {
        Blocks blocks = new Blocks().part(-3, 0, 1, 4, wall, 4, true);
        double y = 0;
        double v = JUMP;
        int next = 0;
        for (int tick = 0; tick < 200 && (y > 0 || tick == 0); tick++) {
            if (v <= 0 && next < more.length) {
                v = more[next++];
            }
            if (LedgeSearch.find(blocks, 0.5, y, 0.7, v, new Dir(0, 1), 0, null) != null) {
                return true;
            }
            y += v;
            v = (v - GRAVITY) * DRAG;
        }
        return false;
    }

    @ParameterizedTest
    @CsvSource({"2,true", "2.5,true", "3,true", "3.13,true", "3.2,false", "3.5,false"})
    void withAJump(double wall, boolean gets) {
        assertEquals(gets, reaches(wall));
    }

    @ParameterizedTest
    @CsvSource({"4,true", "4.38,true", "4.5,false"})
    void withTheDoubleJumpToo(double wall, boolean gets) {
        assertEquals(gets, reaches(wall, MobilityTuning.defaults().doubleJumpVelocity()));
    }

    @ParameterizedTest
    @CsvSource({"5,true", "5.74,true", "6,false"})
    void andWithOneJumpOffAWall(double wall, boolean gets) {
        assertEquals(gets, reaches(wall, MovesTuning.defaults().wallJumpUp(), MobilityTuning.defaults().doubleJumpVelocity()));
    }

    /** A wall of 7 with none in front stays closed: three jumps off walls need two of them. */
    @ParameterizedTest
    @CsvSource({"7"})
    void sevenCloses(double wall) {
        assertFalse(reaches(wall, MovesTuning.defaults().wallJumpUp(), MobilityTuning.defaults().doubleJumpVelocity()));
    }
}
