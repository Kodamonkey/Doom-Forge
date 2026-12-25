package dev.doomforge.grave.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MapTilesTest {
    private static final int RADIUS = 6;
    private final MapTiles tiles = new MapTiles();

    @Test
    void chunksKeepTheirSign() {
        long chunk = MapTiles.chunk(-7, -300);
        assertEquals(-7, MapTiles.x(chunk));
        assertEquals(-300, MapTiles.z(chunk));
        assertEquals(9, MapTiles.square(-7));
    }

    @Test
    void itFillsFromTheMiddleOutAndEachChunkOnce() {
        Set<Long> seen = new HashSet<>();
        int lastFar = 0;
        for (long c = next(); c != MapTiles.NONE; c = next()) {
            int x = MapTiles.x(c) + 3;
            int z = MapTiles.z(c) - 2;
            assertTrue(x * x + z * z >= lastFar);
            lastFar = x * x + z * z;
            assertTrue(seen.add(c));
            tiles.read(MapTiles.x(c), MapTiles.z(c), 0);
        }
        assertEquals(13 * 13, seen.size());
    }

    private long next() {
        return tiles.missing(-3, 2, RADIUS, (x, z) -> true);
    }

    @Test
    void chunksNotLoadedWait() {
        assertEquals(MapTiles.NONE, tiles.missing(0, 0, RADIUS, (x, z) -> false));
        assertEquals(MapTiles.chunk(1, 0), tiles.missing(0, 0, RADIUS, (x, z) -> x == 1 && z == 0));
    }

    @Test
    void walkingEmptiesWhatWrapsAround() {
        tiles.read(-6, 0, 0);
        Set<String> emptied = new HashSet<>();
        tiles.leaveBehind(0, 0, RADIUS, (c, r) -> emptied.add(c + " " + r));
        assertTrue(emptied.isEmpty());
        tiles.leaveBehind(4, 0, RADIUS, (c, r) -> emptied.add(c + " " + r));
        assertEquals(Set.of("10 0"), emptied);
        assertFalse(tiles.holds(-6, 0));
    }

    @Test
    void theGroundUnderfootIsReadAgainSooner() {
        tiles.read(0, 0, 0);
        tiles.read(5, 5, 0);
        assertEquals(MapTiles.NONE, tiles.old(0, 0, RADIUS, 19, (x, z) -> true));
        assertEquals(MapTiles.chunk(0, 0), tiles.old(0, 0, RADIUS, 20, (x, z) -> true));
        tiles.read(0, 0, 239);
        assertEquals(MapTiles.chunk(5, 5), tiles.old(0, 0, RADIUS, 240, (x, z) -> true));
    }
}
