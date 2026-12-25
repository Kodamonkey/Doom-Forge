package dev.doomforge.grave.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What the map points at. Each part of the mod keeps its own list here with {@link #set} whenever it changes;
 * the map does the rest. Everything is forgotten on leaving a world. Main thread only.
 */
public final class MapMarks {
    /** In the order of the picture. The later ones are drawn over the earlier ones. */
    public enum Kind {
        /** A place where nothing is left to do: the same drawing, as if it were far away. */
        CLEARED(4, 0x8A8494, 0.45F),
        STRUCTURE(4, 0xCFC9D8),
        FORGE(1, 0xF97316),
        SPARK(3, 0x7CC4FF),
        RIVAL(2, 0xE8374B),
        TOMBSTONE(0, 0x3DDC84);

        /** Its place in map_marks.png. */
        final int column;
        final int rgb;
        final float alpha;

        Kind(int column, int rgb) {
            this(column, rgb, 1);
        }

        Kind(int column, int rgb, float alpha) {
            this.column = column;
            this.rgb = rgb;
            this.alpha = alpha;
        }
    }

    /** Shown only in its own dimension. */
    public record Mark(Kind kind, ResourceKey<Level> dimension, double x, double y, double z) {
        public Mark(Kind kind, ResourceKey<Level> dimension, Vec3 at) {
            this(kind, dimension, at.x, at.y, at.z);
        }

        double farFrom(Vec3 from) {
            double dx = x - from.x;
            double dz = z - from.z;
            return dx * dx + dz * dz;
        }
    }

    /** How many of a kind stick to the edge at once: the nearest ones. */
    private static final int AT_THE_EDGE = 3;
    private static final Map<String, List<Mark>> BY_SOURCE = new HashMap<>();

    private MapMarks() {
    }

    /** Replaces everything this source had said before. An empty list takes its marks off the map. */
    public static void set(String source, Collection<Mark> marks) {
        if (marks.isEmpty()) {
            BY_SOURCE.remove(source);
        } else {
            BY_SOURCE.put(source, List.copyOf(marks));
        }
    }

    /** What to draw around this place, the most important last. */
    static List<Mark> around(ResourceKey<Level> dimension, Vec3 center, double reach) {
        if (BY_SOURCE.isEmpty()) {
            return List.of();
        }
        List<Mark> here = new ArrayList<>();
        for (List<Mark> marks : BY_SOURCE.values()) {
            for (Mark mark : marks) {
                if (mark.dimension == dimension) {
                    here.add(mark);
                }
            }
        }
        here.sort(Comparator.comparingDouble(m -> m.farFrom(center)));
        int[] far = new int[Kind.values().length];
        here.removeIf(m -> m.farFrom(center) > reach * reach
                && (m.kind == Kind.CLEARED || ++far[m.kind.ordinal()] > AT_THE_EDGE));
        here.sort(Comparator.comparing(Mark::kind));
        return here;
    }

    /** On leaving a world. */
    static void clear() {
        BY_SOURCE.clear();
    }
}
