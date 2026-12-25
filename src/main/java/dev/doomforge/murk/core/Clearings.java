package dev.doomforge.murk.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The places kept clear of fog. Immutable. Asking looks only at those near, however many there are. */
public final class Clearings {
    public static final Clearings NONE = new Clearings(List.of());

    /** Half the blocks over which the fog comes back at the edge of a clearing, whose radius is in the middle. */
    static final double SOFT = 4;
    private static final int CELL_BITS = 6;

    /**
     * A sphere around the middle of a block.
     *
     * @param lasting it stays when its block goes
     */
    public record Spot(int x, int y, int z, int radius, boolean lasting) {
    }

    private final List<Spot> spots;
    private final Map<Long, Spot[]> cells = new HashMap<>();

    public Clearings(Collection<Spot> spots) {
        this.spots = List.copyOf(spots);
        Map<Long, List<Spot>> byCell = new HashMap<>();
        for (Spot s : this.spots) {
            double reach = s.radius + SOFT;
            for (long cx = cell(s.x + 0.5 - reach); cx <= cell(s.x + 0.5 + reach); cx++) {
                for (long cz = cell(s.z + 0.5 - reach); cz <= cell(s.z + 0.5 + reach); cz++) {
                    byCell.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(s);
                }
            }
        }
        byCell.forEach((key, list) -> cells.put(key, list.toArray(Spot[]::new)));
    }

    public List<Spot> spots() {
        return spots;
    }

    /** What is left of the fog here: 1 far from every clearing, 0 inside one. */
    public double left(double x, double y, double z) {
        if (cells.isEmpty()) {
            return 1;
        }
        Spot[] near = cells.get(key(cell(x), cell(z)));
        if (near == null) {
            return 1;
        }
        double left = 1;
        for (Spot s : near) {
            double dx = x - s.x - 0.5;
            double dy = y - s.y - 0.5;
            double dz = z - s.z - 0.5;
            double square = dx * dx + dy * dy + dz * dz;
            double reach = s.radius + SOFT;
            if (square < reach * reach) {
                left = Math.min(left, Smooth.step(s.radius - SOFT, reach, Math.sqrt(square)));
            }
        }
        return left;
    }

    private static long cell(double at) {
        return (long) Math.floor(at) >> CELL_BITS;
    }

    private static long key(long cx, long cz) {
        return cx << 32 ^ cz & 0xFFFFFFFFL;
    }
}
