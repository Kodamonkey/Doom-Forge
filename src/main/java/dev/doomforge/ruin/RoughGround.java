package dev.doomforge.ruin;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * The height of land that does not exist yet, to within a block or so nearly everywhere. The exact question,
 * {@code ChunkGenerator.getBaseHeight}, takes almost two milliseconds for each column: too much to look around with.
 */
final class RoughGround {
    private static final int HIGHEST = 250;
    private static final int LOWEST = 40;
    /** The smooth shape of the land lies this much under the real one, or less. */
    private static final int UNDER = 18;
    private static final int STRIDE = 16;
    private static final int STEP = 4;

    private final DensityFunction shape;
    private final DensityFunction real;

    RoughGround(RandomState random) {
        shape = random.router().initialDensityWithoutJaggedness();
        real = random.router().finalDensity();
    }

    /** First height with nothing in it, like the one the generator gives. */
    int height(int x, int z) {
        int smooth = down(shape, x, HIGHEST, z, STRIDE);
        return down(real, x, Math.min(HIGHEST, smooth + UNDER), z, STEP);
    }

    private static int down(DensityFunction density, int x, int from, int z, int step) {
        int solid = from;
        while (solid > LOWEST && !solid(density, x, solid, z)) {
            solid -= step;
        }
        int empty = solid + step;
        while (empty - solid > 1) {
            int middle = (solid + empty) / 2;
            if (solid(density, x, middle, z)) {
                solid = middle;
            } else {
                empty = middle;
            }
        }
        return empty;
    }

    private static boolean solid(DensityFunction density, int x, int y, int z) {
        return density.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0;
    }
}
