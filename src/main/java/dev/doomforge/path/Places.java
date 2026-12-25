package dev.doomforge.path;

import dev.doomforge.DoomForge;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.ruin.Standing;
import dev.doomforge.ruin.core.RuinKind;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;

/** The structures behind each {@link PlaceKind}. */
final class Places {
    private Places() {
    }

    /** Empty in a world whose data does not have it. */
    static Optional<Holder.Reference<Structure>> structure(ServerLevel level, PlaceKind kind) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(ResourceKey.create(Registries.STRUCTURE,
                ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, kind.structure())));
    }

    /**
     * Where exactly the one that starts in this chunk stands, worked out again as the world was made: no chunk is
     * loaded. Empty if the land does not hold one there. As {@code StructureCheck.canCreateStructure}, except that
     * those the config no longer builds are found too: they may have been built before.
     */
    static Optional<BlockPos> exact(ServerLevel level, Structure structure, ChunkPos chunk) {
        ServerChunkCache chunks = level.getChunkSource();
        Structure.GenerationContext context = new Structure.GenerationContext(level.registryAccess(), chunks.getGenerator(),
                chunks.getGenerator().getBiomeSource(), chunks.randomState(), level.getStructureManager(), level.getSeed(), chunk,
                level, structure.biomes()::contains);
        return (structure instanceof Standing ours ? ours.whereItStands(context) : structure.findValidGenerationPoint(context))
                .map(Structure.GenerationStub::position);
    }

    /**
     * Whether this forge is the one of this ruin. Being near is not enough: two ruins may have moved towards each other.
     *
     * @param ruin exactly where it stands
     */
    static boolean isForgeOf(BlockPos ruin, BlockPos forge) {
        int reach = RuinKind.FALLEN_FORGE.reach();
        return Math.abs(ruin.getX() - forge.getX()) <= reach && Math.abs(ruin.getZ() - forge.getZ()) <= reach;
    }

    /** Whether both are the same place, for something that belongs to it. */
    static boolean within(PlaceKind kind, BlockPos place, int x, int z) {
        return Math.max(Math.abs(place.getX() - x), Math.abs(place.getZ() - z)) <= kind.around();
    }
}
