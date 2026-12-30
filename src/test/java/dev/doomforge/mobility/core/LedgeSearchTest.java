package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LedgeSearchTest {
    private static final Dir AHEAD = new Dir(0, 1);

    /** A wall whose face is at z = 1 and whose top is at this height. Whoever is at z = 0.7 touches it. */
    private static Blocks wall(int top) {
        return new Blocks().fill(-3, 0, 1, 3, top - 1, 3);
    }

    private static Ledge find(Solids blocks, double y, double dy, double z, Dir wish) {
        return LedgeSearch.find(blocks, 0.5, y, z, dy, wish, 0, null);
    }

    @ParameterizedTest
    @CsvSource({"1.39,false", "1.41,true", "1.58,true", "1.89,true", "1.91,false"})
    void theEdgeIsAboveTheFeetByThisMuch(double above, boolean found) {
        assertEquals(found, find(wall(4), 4 - above, 0, 0.7, AHEAD) != null);
    }

    @Test void itSaysWhereTheEdgeIs() {
        Ledge ledge = find(wall(4), 2.4, 0, 0.7, AHEAD);
        assertEquals(new Ledge(Wall.at(0, -1, 1), 1, 4), ledge);
    }

    @ParameterizedTest
    @CsvSource({"0.7,true", "0.26,true", "0.24,false"})
    void itIsNearEnough(double z, boolean found) {
        assertEquals(found, find(wall(4), 2.4, 0, z, AHEAD) != null);
    }

    @Test void theWholeWayOfTheTickCounts() {
        assertNotNull(find(wall(4), 2.9, -1.2, 0.7, AHEAD)); // From over the window to under it.
        assertNull(find(wall(4), 2.9, -0.1, 0.7, AHEAD));
        assertNotNull(find(wall(4), 1.8, 0.4, 0.7, AHEAD));
        assertNull(find(wall(4), 1.8, 0.2, 0.7, AHEAD));
    }

    @ParameterizedTest
    @CsvSource({"0,true", "55,true", "65,false", "120,false", "180,false", "-55,true"})
    void onlyWhoeverGoesForTheWall(double degrees, boolean found) {
        double a = Math.toRadians(degrees);
        // Nothing to the sides: the wall is only ahead.
        assertEquals(found, find(wall(4), 2.4, 0, 0.7, new Dir(Math.sin(a), Math.cos(a))) != null);
    }

    @Test void thereHasToBeRoomToStand() {
        assertNull(find(wall(4).fill(-3, 5, 1, 3, 5, 3), 2.4, 0, 0.7, AHEAD));
        assertNotNull(find(wall(4).fill(-3, 6, 1, 3, 6, 3), 2.4, 0, 0.7, AHEAD));
        assertNull(find(wall(4).fill(-3, 4, 1, 3, 4, 1), 2.4, 0, 0.7, AHEAD)); // The next block is on it.
    }

    @Test void andToGoUp() {
        assertNull(find(wall(4).fill(-3, 4, 0, 3, 4, 0), 2.4, 0, 0.7, AHEAD));
    }

    @Test void aThinTopIsNoEdge() {
        assertNull(find(new Blocks().part(-3, 0, 1, 3, 4, 1.4, true), 2.4, 0, 0.7, AHEAD));
        assertNotNull(find(new Blocks().part(-3, 0, 1, 3, 4, 1.5, true), 2.4, 0, 0.7, AHEAD));
    }

    @Test void norIsWhatNobodyCanHold() {
        assertNull(find(new Blocks().part(-3, 0, 1, 3, 4, 2, false), 2.4, 0, 0.7, AHEAD));
    }

    @Test void nobodyHangsWithTheBodyPastTheCorner() {
        Blocks one = new Blocks().fill(0, 0, 1, 0, 3, 1);
        assertNotNull(LedgeSearch.find(one, 0.95, 2.4, 0.7, 0, AHEAD, 0, null));
        assertNull(LedgeSearch.find(one, 1.05, 2.4, 0.7, 0, AHEAD, 0, null));
    }

    @Test void aSlabIsAnEdgeAtItsOwnHeight() {
        Blocks slab = wall(3).part(-3, 3, 1, 3, 3.5, 3, true);
        assertEquals(3.5, find(slab, 1.9, 0, 0.7, AHEAD).top());
    }

    @Test void theServerForgivesHalfABlock() {
        assertNotNull(LedgeSearch.find(wall(4), 0.5, 3.0, 0.7, 0, AHEAD, LedgeSearch.SLACK, null));
        assertNotNull(LedgeSearch.find(wall(4), 0.5, 2.4, -0.2, 0, AHEAD, LedgeSearch.SLACK, null));
        assertNull(LedgeSearch.find(wall(4), 0.5, 3.2, 0.7, 0, AHEAD, LedgeSearch.SLACK, null));
    }

    @Test void anotherEdgeGoesBeforeTheOneJustLeft() {
        // Two steps, both within the server's reach.
        Blocks steps = new Blocks().fill(-3, 0, 1, 3, 3, 1).part(-3, 0, 2, 3, 4, 4, true);
        Ledge first = LedgeSearch.find(steps, 0.5, 2.4, 0.7, 0, AHEAD, 0, null);
        assertNotNull(first);
        assertEquals(first, LedgeSearch.find(steps, 0.5, 2.4, 0.7, 0, AHEAD, 0, first), "there is no other");
    }
}
