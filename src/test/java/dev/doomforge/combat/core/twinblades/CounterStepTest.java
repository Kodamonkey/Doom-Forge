package dev.doomforge.combat.core.twinblades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.twinblades.CounterStep.Landing;
import dev.doomforge.sorcery.core.Vec;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class CounterStepTest {
    private static final double HALF = 0.3;
    private static final Vec PLAYER = new Vec(0, 64, 0);
    private static final Vec FOE = new Vec(0, 64, 3);

    private static CounterStep.Room room(Predicate<Vec> fits, BiPredicate<Vec, Vec> clear) {
        return new CounterStep.Room() {
            @Override
            public boolean fits(Vec feet) {
                return fits.test(feet);
            }

            @Override
            public boolean clear(Vec from, Vec to) {
                return clear.test(from, to);
            }
        };
    }

    private static Landing land(Predicate<Vec> fits) {
        return CounterStep.land(PLAYER, FOE, HALF, HALF, room(fits, (a, b) -> true));
    }

    @Test
    void inTheOpenItIsRightBehind() {
        Landing landing = land(at -> true);
        assertTrue(landing.behind());
        assertEquals(0, landing.at().x(), 1e-9);
        assertEquals(64, landing.at().y());
        assertEquals(4.1, landing.at().z(), 1e-9);
    }

    @Test
    void theBiggerTheEnemyTheFurther() {
        Landing landing = CounterStep.land(PLAYER, FOE, HALF, 1.5, room(at -> true, (a, b) -> true));
        assertEquals(5.3, landing.at().z(), 1e-9);
    }

    @Test
    void withSomethingRightBehindItGoesToOneSideOfTheBack() {
        Landing landing = land(at -> Math.abs(at.x()) > 0.4);
        assertTrue(landing.behind());
        assertTrue(landing.at().z() > FOE.z(), "still past the enemy");
        assertEquals(1.1, landing.at().subtract(FOE).length(), 1e-9);
    }

    @Test
    void aStepUpOrDownIsNoObstacle() {
        assertEquals(65, land(at -> at.y() == 65).at().y());
        assertEquals(63, land(at -> at.y() == 63).at().y());
        Landing higher = CounterStep.land(PLAYER, new Vec(0, 66, 3), HALF, HALF, room(at -> at.y() == 66, (a, b) -> true));
        assertTrue(higher.behind(), "it counts from where the enemy stands");
    }

    @Test
    void anEnemyInTheAirIsPassedUnderneath() {
        Landing landing = CounterStep.land(PLAYER, new Vec(0, 67.5, 3), HALF, HALF, room(at -> at.y() == 64, (a, b) -> true));
        assertTrue(landing.behind());
        assertEquals(64, landing.at().y());
    }

    @Test
    void againstAWallThePlayerStaysInFrontAndNear() {
        Landing landing = land(at -> at.z() < FOE.z());
        assertFalse(landing.behind());
        assertEquals(1.9, landing.at().z(), 1e-9);
    }

    @Test
    void itNeverGoesThroughAWall() {
        // A pane right behind the enemy, and a room with floor on the other side.
        Landing landing = CounterStep.land(PLAYER, FOE, HALF, HALF, room(at -> true, (a, b) -> a.z() < 3.5 == b.z() < 3.5));
        assertFalse(landing.at().z() > 3.5);
    }

    @Test
    void withNoRoomAtAllNobodyMoves() {
        Landing landing = land(at -> false);
        assertFalse(landing.behind());
        assertEquals(PLAYER, landing.at());
    }

    @Test
    void oneAlreadyTouchingTheEnemyIsNotPushedBack() {
        Vec near = new Vec(0, 64, 2.5);
        Landing landing = CounterStep.land(near, FOE, HALF, HALF, room(at -> at.z() < FOE.z(), (a, b) -> true));
        assertEquals(near, landing.at());
    }

    @Test
    void insideTheEnemyThereIsNoBehind() {
        Landing landing = CounterStep.land(FOE, FOE, HALF, HALF, room(at -> true, (a, b) -> true));
        assertFalse(landing.behind());
        assertEquals(FOE, landing.at());
    }

    @Test
    void theStrideArrivesOnTimeHoweverTheEnemyMoves() {
        Vec at = PLAYER;
        for (int left = 4; left > 0; left--) {
            Vec goal = new Vec(0.2 * (4 - left), 64, 4.1);
            at = at.plus(CounterStep.stride(at, goal, left));
        }
        assertEquals(0.6, at.x(), 1e-9);
        assertEquals(4.1, at.z(), 1e-9);
        assertEquals(Vec.ZERO, CounterStep.stride(PLAYER, FOE, 0));
    }
}
