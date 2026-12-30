package dev.doomforge.mobility.core;

import dev.doomforge.mobility.core.Solids.Solid;
import java.util.List;

/** Somebody standing, as far as walls and ceilings go. */
final class Body {
    static final double HALF = 0.3;
    static final double HEIGHT = 1.8;
    /** Touching is not being inside. */
    static final double HAIR = 1e-4;

    private Body() {}

    /** Whether there is room for one whose feet are here. */
    static boolean fits(List<Solid> solids, double x, double y, double z) { return fits(solids, x, y, y + HEIGHT, z); }

    /** The same from the feet at one height to the head at another. */
    static boolean fits(List<Solid> solids, double x, double feet, double head, double z) {
        for (Solid solid : solids) {
            if (meets(solid, x, feet, head, z)) return false;
        }
        return true;
    }

    static boolean meets(Solid solid, double x, double feet, double head, double z) {
        return solid.meets(x - HALF + HAIR, feet + HAIR, z - HALF + HAIR, x + HALF - HAIR, head - HAIR, z + HALF - HAIR);
    }
}
