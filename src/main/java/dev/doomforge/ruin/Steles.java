package dev.doomforge.ruin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ServerLevelAccessor;

/** Stones that tell the story, one short text each. */
public final class Steles {
    private Steles() {
    }

    /** Also from world generation. The words are the language key {@code stele.doomforge.<text>}. */
    public static void place(ServerLevelAccessor level, BlockPos pos, Direction facing, String text) {
    }
}
