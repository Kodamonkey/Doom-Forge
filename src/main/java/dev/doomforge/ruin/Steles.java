package dev.doomforge.ruin;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ServerLevelAccessor;

/** Stones that tell the story, one short text each. */
public final class Steles {
    /** All there are, in the order in which a player is likely to find them. */
    public static final List<String> TEXTS = List.of("forge_1", "forge_2", "forge_3", "bastion_1", "bastion_2",
            "hollow", "tower_1", "tower_2", "foundry_1", "foundry_2",
            "foundry_3");

    private Steles() {
    }

    /**
     * Also from world generation. The words are the language key {@code stele.doomforge.<text>}. It is two blocks
     * high: {@code pos} is the lower one, and {@code facing} the side with the letters.
     */
    public static void place(ServerLevelAccessor level, BlockPos pos, Direction facing, String text) {
        TallStoneBlock.put(level, pos, RuinRegistry.STELE.get().defaultBlockState()
                .setValue(TallStoneBlock.FACING, facing));
        if (level.getBlockEntity(pos) instanceof SteleEntity stele) {
            stele.write(text);
        }
    }
}
