package dev.doomforge.place.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.place.core.BridgeSite.Cell;
import dev.doomforge.place.core.BridgeSite.Kind;
import dev.doomforge.place.core.BridgeSite.Land;
import dev.doomforge.place.core.BridgeSite.Piece;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

/** Where the bridge fits, and that it never touches what somebody made. */
class BridgeSiteTest {
    private static final int SEA = 64;

    /** Hills of earth, with whatever each test puts on them. */
    private static final class Ground implements Land {
        final IntBinaryOperator height;
        final Map<String, Cell> put = new HashMap<>();
        int seen = 1000;

        Ground(IntBinaryOperator height) {
            this.height = height;
        }

        void put(int x, int y, int z, Cell what) {
            put.put(x + " " + y + " " + z, what);
        }

        @Override
        public boolean loaded(int x, int z) {
            return Math.max(Math.abs(x), Math.abs(z)) <= seen;
        }

        @Override
        public int top(int x, int z) {
            for (int y = SEA + 40; y > SEA - 20; y--) {
                Cell at = at(x, y - 1, z);
                if (at != Cell.FREE) {
                    return y;
                }
            }
            return SEA - 20;
        }

        @Override
        public Cell at(int x, int y, int z) {
            Cell own = put.get(x + " " + y + " " + z);
            return own != null ? own : y < height.applyAsInt(x, z) ? Cell.NATURAL : Cell.FREE;
        }

        /** Walls, a roof and a floor. */
        void house(int x, int z, int half) {
            int floor = top(x, z);
            for (int i = -half; i <= half; i++) {
                for (int j = -half; j <= half; j++) {
                    put(x + i, floor - 1, z + j, Cell.BUILT);
                    put(x + i, floor + 4, z + j, Cell.BUILT);
                    if (Math.max(Math.abs(i), Math.abs(j)) == half) {
                        for (int y = 0; y < 4; y++) {
                            put(x + i, floor + y, z + j, Cell.BUILT);
                        }
                    }
                }
            }
        }
    }

    private static Ground flat() {
        return new Ground((x, z) -> SEA);
    }

    private static Optional<BridgeSite> find(Land land, BridgeSite.Search search) {
        while (!search.over()) {
            Optional<BridgeSite> found = search.look(land, 200, site -> true);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    private static double far(BridgeSite site) {
        return Math.hypot(site.x(), site.z());
    }

    /** Each piece where there was nothing but air, plants or water, and none twice. */
    private static void harmless(Land land, BridgeSite site) {
        Set<String> places = new HashSet<>();
        for (Piece piece : site.pieces()) {
            Cell was = land.at(piece.x(), piece.y(), piece.z());
            assertTrue(was == Cell.FREE || was == Cell.WATER, piece + " was " + was);
            assertTrue(places.add(piece.x() + " " + piece.y() + " " + piece.z()), piece + " twice");
        }
    }

    // ---- Its shape

    @Test
    void theBridgeOfTheDesign() {
        BridgeSite site = BridgeSite.fits(flat(), 0, 0, true).orElseThrow();
        assertEquals(15 * 3, site.pieces().stream().filter(p -> p.kind() == Kind.DECK).count());
        assertTrue(site.pieces().stream().filter(p -> p.kind() == Kind.DECK).allMatch(p -> p.y() == SEA + 2), "three over the ground");
        assertEquals(2 * 3 * 3, site.pieces().stream().filter(p -> p.kind() == Kind.STEP).count());
        assertEquals(2, site.pieces().stream().filter(p -> p.kind() == Kind.LANTERN).count());
        assertEquals(SEA + 3, site.floor());
        assertTrue(site.whole());
        harmless(flat(), site);
        assertTrue(site.pieces().stream().allMatch(p -> Math.abs(p.x()) <= 10 && Math.abs(p.z()) <= 2 && p.y() < SEA + 8));
    }

    @Test
    void itMayLieEitherWay() {
        BridgeSite site = BridgeSite.fits(flat(), 0, 0, false).orElseThrow();
        assertTrue(site.pieces().stream().allMatch(p -> Math.abs(p.z()) <= 10 && Math.abs(p.x()) <= 2));
        assertTrue(site.on(0.5, SEA + 3, 7));
        assertFalse(site.on(7, SEA + 3, 0.5));
    }

    @Test
    void whoeverStepsOnItIsOnItAndWhoeverIsBelowIsNot() {
        BridgeSite site = BridgeSite.fits(flat(), 0, 0, true).orElseThrow();
        assertTrue(site.on(0.5, SEA + 3, 0.5));
        assertTrue(site.on(-7, SEA + 3, 1.5));
        assertFalse(site.on(0.5, SEA, 0.5));
        assertFalse(site.on(12, SEA + 3, 0.5));
        assertFalse(site.on(0.5, SEA + 3, 4));
        assertTrue(site.near(13, 0.5));
        assertFalse(site.near(25, 0.5));
    }

    /** From end to end somebody walks up and down without a jump, whatever the ground does under it. */
    @Test
    void itIsWalkedWithoutJumping() {
        SplittableRandom random = new SplittableRandom(7);
        int fitted = 0;
        for (int i = 0; i < 4000; i++) {
            int[] heights = random.ints(64, 0, 3).toArray();
            int coarse = 1 + random.nextInt(9);
            Ground land = new Ground((x, z) -> SEA + heights[Math.floorMod(Math.floorDiv(x, coarse) * 5 + Math.floorDiv(z, 9), 64)]);
            Optional<BridgeSite> found = BridgeSite.fits(land, 0, 0, true);
            if (found.isEmpty()) {
                continue;
            }
            fitted++;
            harmless(land, found.get());
            Map<String, Integer> tops = new HashMap<>();
            found.get().pieces().stream().filter(p -> p.kind() == Kind.DECK || p.kind() == Kind.STEP)
                    .forEach(p -> tops.merge(p.x() + " " + p.z(), p.y() + 1, Math::max));
            int before = land.top(-11, 0);
            for (int x = -10; x <= 11; x++) {
                int now = tops.getOrDefault(x + " 0", land.top(x, 0));
                assertTrue(Math.abs(now - before) <= 1, "from " + before + " to " + now + " at " + x);
                before = now;
            }
        }
        assertTrue(fitted > 20, fitted + " fitted");
    }

    /** Nothing of it hangs in the air: what is under a step or a pillar is another piece or the ground. */
    @Test
    void itStandsOnTheGround() {
        Ground land = new Ground((x, z) -> SEA + (x < -6 ? 1 : 0));
        BridgeSite site = BridgeSite.fits(land, 0, 0, true).orElseThrow();
        Set<String> all = new HashSet<>();
        site.pieces().forEach(p -> all.add(p.x() + " " + p.y() + " " + p.z()));
        for (Piece piece : site.pieces()) {
            if (piece.kind() == Kind.STEP || piece.kind() == Kind.PILLAR || piece.kind() == Kind.POST || piece.kind() == Kind.LANTERN
                    || piece.kind() == Kind.FILL) {
                assertTrue(all.contains(piece.x() + " " + (piece.y() - 1) + " " + piece.z())
                        || land.at(piece.x(), piece.y() - 1, piece.z()) == Cell.NATURAL, piece + " stands on nothing");
            }
        }
    }

    // ---- Where it does not go

    @Test
    void notOnSteepGround() {
        assertTrue(BridgeSite.fits(new Ground((x, z) -> SEA + (x > 0 ? 3 : 0)), 0, 0, true).isEmpty());
    }

    @Test
    void notWhereTheLandIsNotThere() {
        Ground land = flat();
        land.seen = 9;
        assertTrue(BridgeSite.fits(land, 0, 0, true).isEmpty());
    }

    @Test
    void overWaterButWithBothEndsOnLand() {
        Ground river = flat();
        for (int x = -4; x <= 4; x++) {
            for (int z = -5; z <= 5; z++) {
                for (int y = SEA - 3; y < SEA; y++) {
                    river.put(x, y, z, Cell.WATER);
                }
            }
        }
        BridgeSite site = BridgeSite.fits(river, 0, 0, true).orElseThrow();
        harmless(river, site);
        assertTrue(site.pieces().stream().anyMatch(p -> p.y() == SEA - 3), "its pillar goes down to the bed");
        for (int z = -5; z <= 5; z++) {
            river.put(-10, SEA - 1, z, Cell.WATER);
        }
        assertTrue(BridgeSite.fits(river, 0, 0, true).isEmpty());
    }

    private static Ground river(int deep) {
        Ground river = flat();
        for (int x = -6; x <= 6; x++) {
            for (int z = -5; z <= 5; z++) {
                for (int y = SEA - deep; y < SEA; y++) {
                    river.put(x, y, z, Cell.WATER);
                }
            }
        }
        return river;
    }

    /** It neither hangs in the water nor stands on what somebody has down there. */
    @Test
    void itsPillarsStandOnTheBedOfTheRiver() {
        BridgeSite site = BridgeSite.fits(river(9), 0, 0, true).orElseThrow();
        for (int x : new int[] {-5, 0, 5}) {
            assertTrue(site.pieces().stream().anyMatch(p -> p.kind() == Kind.PILLAR && p.x() == x && p.y() == SEA - 9), "at " + x);
        }
        assertTrue(BridgeSite.fits(river(19), 0, 0, true).isEmpty(), "too deep");
        Ground wreck = river(5);
        wreck.put(5, SEA - 5, -1, Cell.BUILT);
        assertTrue(BridgeSite.fits(wreck, 0, 0, true).isEmpty());
    }

    @Test
    void oneBlockOfSomebodyIsEnough() {
        SplittableRandom random = new SplittableRandom(3);
        for (int i = 0; i < 500; i++) {
            Ground land = flat();
            land.put(random.nextInt(-10, 11), SEA - 1 + random.nextInt(9), random.nextInt(-2, 3), Cell.BUILT);
            assertTrue(BridgeSite.fits(land, 0, 0, true).isEmpty(), land.put.toString());
        }
    }

    @Test
    void twoHundredWithAHouseInTheMiddle() {
        for (int i = 0; i < 200; i++) {
            SplittableRandom random = new SplittableRandom(i);
            double wide = 9 + random.nextInt(20);
            double phase = random.nextDouble(6);
            Ground land = new Ground((x, z) -> SEA + (int) Math.round(1.5 * Math.sin(x / wide + phase) * Math.cos(z / wide)));
            // Where it would go if nobody lived there.
            BridgeSite wanted = find(land, BridgeSite.Search.bridge(0, 0)).orElseThrow();
            land.house(wanted.x() + random.nextInt(-6, 7), wanted.z() + random.nextInt(-2, 3), 2 + random.nextInt(4));
            BridgeSite site = find(land, BridgeSite.Search.bridge(0, 0)).orElseThrow();
            harmless(land, site);
            assertTrue(far(site) >= 60 && far(site) <= 241, "at " + far(site));
        }
    }

    // ---- The search

    @Test
    void asNearAsTheDesignSays() {
        BridgeSite site = find(flat(), BridgeSite.Search.bridge(0, 0)).orElseThrow();
        assertTrue(far(site) >= 60 && far(site) <= 66, "at " + far(site));
    }

    @Test
    void furtherAwayIfThereIsNoRoomNearer() {
        Ground land = new Ground((x, z) -> SEA + (Math.hypot(x, z) < 160 ? 4 * Math.floorMod(x + z, 2) : 0));
        BridgeSite site = find(land, BridgeSite.Search.bridge(0, 0)).orElseThrow();
        assertTrue(far(site) > 160 && far(site) <= 241, "at " + far(site));
    }

    @Test
    void ifItFitsNowhereOnlyTheTwoLanterns() {
        Ground land = new Ground((x, z) -> SEA + (Math.floorMod(x, 14) < 10 && Math.floorMod(z, 14) < 10 ? 0 : 5));
        assertTrue(find(land, BridgeSite.Search.bridge(0, 0)).isEmpty());
        BridgeSite site = find(land, BridgeSite.Search.lanterns(0, 0)).orElseThrow();
        assertFalse(site.whole());
        assertEquals(2, site.pieces().stream().filter(p -> p.kind() == Kind.LANTERN).count());
        assertTrue(site.pieces().stream().noneMatch(p -> p.kind() == Kind.DECK));
        harmless(land, site);
        assertEquals(SEA, site.floor());
        assertTrue(site.on(site.x() + 0.5, SEA, site.z() + 0.5));
    }

    @Test
    void itKnowsWhetherItHasSeenAllThereIs() {
        Ground land = flat();
        land.seen = 30;
        BridgeSite.Search search = BridgeSite.Search.bridge(0, 0);
        assertTrue(find(land, search).isEmpty());
        assertTrue(search.blind());
        BridgeSite.Search all = BridgeSite.Search.bridge(0, 0);
        assertTrue(find(new Ground((x, z) -> SEA + 4 * Math.floorMod(x + z, 2)), all).isEmpty());
        assertFalse(all.blind());
    }

    @Test
    void aPlaceThatIsRefusedIsNotTaken() {
        BridgeSite.Search search = BridgeSite.Search.bridge(0, 0);
        Optional<BridgeSite> found = Optional.empty();
        while (found.isEmpty() && !search.over()) {
            found = search.look(flat(), 100, site -> site.x() > 90);
        }
        assertTrue(found.orElseThrow().x() > 90);
    }

    @Test
    void itIsWrittenAndReadAgain() {
        BridgeSite site = BridgeSite.fits(flat(), 40, -7, false).orElseThrow();
        BridgeSite read = BridgeSite.read(site.write()).orElseThrow();
        assertEquals(site.bare(), read);
        assertTrue(read.on(40.5, SEA + 3, -1));
        assertTrue(BridgeSite.read("").isEmpty());
        assertTrue(BridgeSite.read("1 2 x bridge x").isEmpty());
    }
}
