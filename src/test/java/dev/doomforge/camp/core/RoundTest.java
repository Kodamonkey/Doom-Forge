package dev.doomforge.camp.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.ruin.core.Spot;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoundTest {
    private static final Spot A = new Spot(0, 0, 0);
    private static final Spot B = new Spot(4, 0, 0);
    private static final Round WALK = new Round(List.of(new Round.Stop(B, new Spot(9, 0, 0), 48, 120), new Round.Stop(A, new Spot(-5, 0, 0), 168, 240)));

    @Test
    void walksBetweenItsStopsAndLooksWhereItGoes() {
        assertEquals(new Round.Pose(0, 0, 0, 4, 0), WALK.pose(0));
        assertEquals(new Round.Pose(2, 0, 0, 4, 0), WALK.pose(24));
        assertEquals(new Round.Pose(4, 0, 0, 5, 0), WALK.pose(48));
        assertEquals(new Round.Pose(2, 0, 0, -4, 0), WALK.pose(144));
        assertEquals(new Round.Pose(0, 0, 0, -5, 0), WALK.pose(200));
        assertEquals(WALK.pose(30), WALK.pose(30 + 7L * Round.PERIOD));
        assertEquals(WALK.pose(200), WALK.pose(-40));
    }

    @Test
    void neverJumps() {
        Round.Pose before = WALK.pose(-1);
        for (int tick = 0; tick < Round.PERIOD; tick++) {
            Round.Pose now = WALK.pose(tick);
            assertTrue(Math.abs(now.x() - before.x()) <= 1.0 / Round.PACE + 1e-9, "at " + tick);
            before = now;
        }
    }

    @Test
    void whoeverTurnsLeavesItsGap() {
        Round round = Round.turning(A, new Spot(0, 0, 9), new Spot(9, 0, 0));
        int away = 0;
        for (int tick = 0; tick < Round.PERIOD; tick++) {
            away += round.pose(tick).lookX() > 0 ? 1 : 0;
        }
        assertEquals(Round.GAP, away);
    }
}
