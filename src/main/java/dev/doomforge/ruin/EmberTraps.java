package dev.doomforge.ruin;

import dev.doomforge.rival.Arena;
import dev.doomforge.ruin.core.TrapPlan;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;

/** Puts and settles the blocks that people the ruins. */
public final class EmberTraps {
    private EmberTraps() {
    }

    /** Also from world generation. With an arena it holds a guardian and arms itself again until it is spent. */
    public static void place(ServerLevelAccessor level, BlockPos pos, TrapPlan plan, @Nullable Arena arena) {
    }

    /** The guardian that came out of here is dead: it never comes back. */
    public static void spend(ServerLevel level, BlockPos trap) {
    }
}
