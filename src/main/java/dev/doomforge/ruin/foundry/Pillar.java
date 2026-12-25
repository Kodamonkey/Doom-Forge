package dev.doomforge.ruin.foundry;

import dev.doomforge.ruin.foundry.core.Cell;
import dev.doomforge.ruin.foundry.core.Rooms;
import net.minecraft.world.level.block.state.BlockState;

/** What the six pillars of the hall are made of, for whoever has to put one back. */
public final class Pillar {
    public static final int HEIGHT = Rooms.PILLAR_HEIGHT;

    private Pillar() {
    }

    /** @param x,z from the middle of its foot, from -1 to 1 */
    public static BlockState state(int x, int row, int z) {
        return Palette.of(Cell.of(Rooms.pillar(x, row, z)));
    }
}
