package dev.doomforge.mobility.core;

import dev.doomforge.mobility.core.Solids.Solid;
import java.util.ArrayList;
import java.util.List;

/** Some blocks in the air, for the tests that need walls. */
final class Blocks implements Solids {
    private final List<Solid> all = new ArrayList<>();

    /** Whole blocks, from one corner to the other. */
    Blocks fill(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    part(x, y, z, x + 1, y + 1, z + 1, true);
                }
            }
        }
        return this;
    }

    Blocks part(double x0, double y0, double z0, double x1, double y1, double z1, boolean firm) {
        all.add(new Solid(x0, y0, z0, x1, y1, z1, firm));
        return this;
    }

    @Override
    public List<Solid> in(double x0, double y0, double z0, double x1, double y1, double z1) {
        return all.stream().filter(s -> s.meets(x0, y0, z0, x1, y1, z1)).toList();
    }
}
