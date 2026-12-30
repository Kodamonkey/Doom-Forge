package dev.doomforge.place.core;

import java.util.List;
import java.util.Optional;

/** All that is drawn in the held days. The rest is empty. */
public final class Drawing {
    public static final int MIN_Y = 0;
    public static final int HEIGHT = 256;
    /** Side of a chunk, the piece of ground that the game makes at a time. */
    private static final int CHUNK = 16;

    private static final List<PlacePlan> ALL = List.copyOf(AnvilRoom.ALL);

    private Drawing() {
    }

    public static List<PlacePlan> all() {
        return ALL;
    }

    /** The one that these feet are in, over or under. */
    public static Optional<PlacePlan> around(double x, double z) {
        return ALL.stream().filter(plan -> plan.bounds().column(x, z)).findFirst();
    }

    public static Part at(int x, int y, int z) {
        return around(x, z).map(plan -> plan.at(x, y, z)).orElse(Part.AIR);
    }

    /**
     * Every block that is drawn in a chunk, and none of the air.
     *
     * @param minX its lowest corner
     */
    public static void chunk(int minX, int minZ, Pen pen) {
        Box chunk = new Box(minX, MIN_Y, minZ, minX + CHUNK - 1, MIN_Y + HEIGHT - 1, minZ + CHUNK - 1);
        for (PlacePlan plan : ALL) {
            if (!plan.bounds().meets(chunk)) {
                continue;
            }
            Box here = plan.bounds().shared(chunk);
            for (int x = here.minX(); x <= here.maxX(); x++) {
                for (int z = here.minZ(); z <= here.maxZ(); z++) {
                    for (int y = here.minY(); y <= here.maxY(); y++) {
                        Part part = plan.at(x, y, z);
                        if (part != Part.AIR) {
                            pen.draw(x, y, z, part);
                        }
                    }
                }
            }
        }
    }

    public interface Pen {
        void draw(int x, int y, int z, Part part);
    }
}
