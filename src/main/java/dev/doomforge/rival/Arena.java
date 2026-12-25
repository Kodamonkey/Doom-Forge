package dev.doomforge.rival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;

/**
 * Where a guardian fights. Structures write it down when they are built and {@code ember_trap} hands it over.
 *
 * @param trap     the block that woke the guardian
 * @param centre   the block where it stands and comes back to, on the floor
 * @param radius   blocks from the centre to the wall; farther than this the guardian gives up
 * @param entrance just outside, the floor or the air over it: tombstones of whoever dies inside go here
 * @param pillars  foot of each pillar, if the fight uses them
 */
public record Arena(BlockPos trap, BlockPos centre, int radius, BlockPos entrance, List<BlockPos> pillars) {
    public static final Codec<Arena> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("trap").forGetter(Arena::trap),
            BlockPos.CODEC.fieldOf("centre").forGetter(Arena::centre),
            Codec.INT.fieldOf("radius").forGetter(Arena::radius),
            BlockPos.CODEC.fieldOf("entrance").forGetter(Arena::entrance),
            BlockPos.CODEC.listOf().optionalFieldOf("pillars", List.of()).forGetter(Arena::pillars)
    ).apply(i, Arena::new));

    public Arena {
        pillars = List.copyOf(pillars);
    }
}
