package dev.doomforge.ruin;

import com.mojang.serialization.MapCodec;
import dev.doomforge.DoomForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Keeps a pool of lava out of a ruin. A pool reaches into the next chunk, and that one may have its part of the ruin
 * already: neither the ruin nor its blocks can then do anything about it.
 */
public final class ClearOfRuins extends PlacementFilter {
    private static final ClearOfRuins INSTANCE = new ClearOfRuins();
    static final MapCodec<ClearOfRuins> CODEC = MapCodec.unit(() -> INSTANCE);
    private static final TagKey<Structure> RUINS =
            TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "ruins"));
    /** A pool goes from its corner this far to the south and to the east. */
    private static final int POOL = 15;

    private ClearOfRuins() {
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos corner) {
        WorldGenLevel level = context.getLevel();
        Registry<Structure> structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (int x = corner.getX() >> 4; x <= corner.getX() + POOL >> 4; x++) {
            for (int z = corner.getZ() >> 4; z <= corner.getZ() + POOL >> 4; z++) {
                for (var near : level.getChunk(x, z).getAllReferences().entrySet()) {
                    Holder<Structure> structure = structures.wrapAsHolder(near.getKey());
                    if (!near.getValue().isEmpty() && structure.is(RUINS)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public PlacementModifierType<?> type() {
        return RuinRegistry.CLEAR_OF_RUINS.get();
    }
}
