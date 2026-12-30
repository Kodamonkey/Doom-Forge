package dev.doomforge.folk.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Maps from above: # wall, . floor, D door, C one that is shut, T somebody else, P the post, M where they are. The first row is z = 0. */
class FootingTest {
    private static final class Map implements Ground {
        final String[] rows;

        Map(String... rows) { this.rows = rows; }

        char at(Cell c) {
            return c.z() < 0 || c.z() >= rows.length || c.x() < 0 || c.x() >= rows[c.z()].length() ? '#' : rows[c.z()].charAt(c.x());
        }

        Cell find(char what) {
            for (int z = 0; z < rows.length; z++) {
                int x = rows[z].indexOf(what);
                if (x >= 0) return new Cell(x, 0, z);
            }
            throw new AssertionError(what);
        }

        @Override public boolean stands(Cell c) { return c.y() == 0 && at(c) != '#' && at(c) != 'C'; }
        @Override public boolean gate(Cell c) { return at(c) == 'D' || at(c) == 'C'; }
        @Override public boolean taken(Cell c) { return at(c) == 'T'; }
    }

    private static List<Cell> aside(Map map, double playerX, double playerZ) {
        return Footing.aside(map, map.find('M'), playerX, playerZ, 0, 1, map.find('P'));
    }

    private static double apart(Cell c, double x, double z) { return Math.hypot(c.x() + 0.5 - x, c.z() + 0.5 - z); }

    @Test void inTheOpenTheyGoTwoBlocksAwayAndOutOfTheWay() {
        Map map = new Map(".........", ".........", ".........", "....P....", "....M....", ".........", ".........", ".........", ".........");
        List<Cell> way = aside(map, 4.5, 3.6); // Whoever looks towards more z, right behind them.
        Cell end = way.getLast();
        assertTrue(apart(end, 4.5, 3.6) >= 2, end.toString());
        assertTrue(way.size() <= 3, way.toString());
        assertTrue(Math.abs(end.x() - 4) >= 1, "not straight ahead of them: " + end);
    }

    @Test void neverThroughAWall() {
        Map map = new Map("#######", "#..M..#", "#..P..#", "#######");
        for (Cell c : aside(map, 3.5, 1.5)) {
            assertTrue(map.stands(c), c.toString());
        }
    }

    @Test void neverCuttingACorner() {
        Map map = new Map("M#...", "P.#..", "..#..", "..#..", ".....");
        List<Cell> way = Footing.to(map, map.find('M'), new Cell(3, 0, 0), 20);
        assertFalse(way.isEmpty());
        Cell at = map.find('M');
        for (Cell c : way) {
            if (c.x() != at.x() && c.z() != at.z()) {
                assertTrue(map.stands(new Cell(c.x(), 0, at.z())) && map.stands(new Cell(at.x(), 0, c.z())), at + " " + c);
            }
            at = c;
        }
    }

    @Test void theyLeaveACorridorAndDoNotStayAtItsDoor() {
        Map map = new Map("#######", "#..M..D..", "###P###..", "#######..");
        // Only the room beyond the door is wide.
        Cell end = aside(map, 2.6, 1.5).getLast();
        assertTrue(end.x() >= 7, end.toString());
        assertFalse(Footing.narrow(map, end));
    }

    @Test void norInTheMouthOfACorridorIfThereIsRoomBesideIt() {
        Map map = new Map("###....", "#.M....", "###....", "###P...");
        Cell end = aside(map, 1.5, 1.5).getLast();
        assertTrue(end.z() != 1, "that is where whoever comes out will go: " + end);
        Map only = new Map("######", "#.M...", "####.#", "###P##");
        assertFalse(aside(only, 1.5, 1.5).isEmpty(), "and if there is not, it is better than the corridor");
    }

    @Test void norBeforeADoorThatIsShut() {
        Map map = new Map("#####", "#...#", "#M..C", "#P..#", "#...#", "#####");
        Cell end = aside(map, 1.5, 2.5).getLast();
        assertFalse(end.equals(new Cell(3, 0, 2)), end.toString());
        Map only = new Map("#####", "#M..C", "#P###");
        assertTrue(aside(only, 1.5, 1.5).isEmpty(), "this is a passage");
    }

    @Test void aCorridorWithoutEndKeepsThem() {
        Map map = new Map("###############", ".......M.......", "#######P#######");
        assertTrue(aside(map, 7.5, 1.5).isEmpty(), "they are walked through, which is better than going nowhere");
    }

    @Test void neverFurtherThanSixBlocksFromTheirPost() {
        Map map = new Map("##############", "P......M......", "..............", "##############");
        for (Cell c : aside(map, 6.6, 1.5)) {
            assertTrue(Math.hypot(c.x(), c.z() - 1) <= Footing.REACH, c.toString());
        }
    }

    @Test void nobodyStandsInSomebodyElse() {
        Map map = new Map(".....", ".TTT.", ".TMT.", ".TPT.", ".....");
        Cell end = aside(map, 2.5, 2.4).getLast();
        assertFalse(map.taken(end), end.toString());
    }

    @Test void theirPlaceIsThePostOrTheNearestWideOne() {
        Map open = new Map("...", ".P.", "...");
        assertEquals(Optional.of(open.find('P')), Footing.near(open, open.find('P')));
        Map corridor = new Map("######", "##P...", "####..", "####..");
        Cell at = Footing.near(corridor, corridor.find('P')).orElseThrow();
        assertFalse(Footing.narrow(corridor, at), at.toString());
        Map only = new Map("#####", "##P##", "#####");
        assertEquals(Optional.of(only.find('P')), Footing.near(only, only.find('P')), "a post is a post");
        assertEquals(Optional.empty(), Footing.near(new Map("###", "###"), new Cell(1, 0, 1)));
    }

    @Test void theyGoUpAndDownAStepButNotUpAWall() {
        Ground hill = new Ground() {
            private int height(Cell c) { return c.x() < 2 ? 0 : c.x() < 4 ? 1 : 3; }
            @Override public boolean stands(Cell c) { return Math.abs(c.z()) < 3 && c.x() >= 0 && c.x() < 8 && c.y() == height(c); }
            @Override public boolean gate(Cell c) { return false; }
            @Override public boolean taken(Cell c) { return false; }
        };
        assertEquals(new Cell(3, 1, 0), Footing.to(hill, new Cell(0, 0, 0), new Cell(3, 1, 0), 20).getLast());
        assertTrue(Footing.to(hill, new Cell(0, 0, 0), new Cell(5, 3, 0), 20).isEmpty());
        assertEquals(new Cell(0, 0, 0), Footing.to(hill, new Cell(3, 1, 0), new Cell(0, 0, 0), 20).getLast());
    }

    @Test void backwardsOnlyAsFarAsThereIsFloor() {
        Map map = new Map("....", "....", "....", "....", "....", "####");
        assertEquals(2, Footing.back(map, 1.5, 0, 1.5, 0, 1, 2), 0.01);
        double short_ = Footing.back(map, 1.5, 0, 3.9, 0, 1, 2);
        assertTrue(short_ > 0.5 && short_ < 0.9, "" + short_);
    }

    /** They look for their place again every five seconds: a closed room in the open must not cost a search for each block outside. */
    @Test void aPlaceThatCannotBeReachedIsNotSearchedForAgainAndAgain() {
        String open = ".".repeat(15);
        String[] rows = new String[15];
        Arrays.fill(rows, open);
        rows[6] = "......###......";
        rows[7] = "......#P#......";
        rows[8] = "......###......";
        Map map = new Map(rows);
        int[] asked = new int[1];
        Ground counted = new Ground() {
            @Override public boolean stands(Cell c) { asked[0]++; return map.stands(c); }
            @Override public boolean gate(Cell c) { return map.gate(c); }
            @Override public boolean taken(Cell c) { return map.taken(c); }
        };
        assertEquals(Optional.of(map.find('P')), Footing.near(counted, map.find('P')));
        assertTrue(asked[0] < 1000, "" + asked[0]);
    }
}
