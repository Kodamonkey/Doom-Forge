package dev.doomforge.progress;

import dev.doomforge.DoomForge;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Points at the nearest ruin with a forge that this player has not lit yet. */
public final class NearestForge implements GuideTargets {
    /** Structures with a forge. Empty, and that is fine, while nobody adds any. */
    public static final TagKey<Structure> FORGES =
            TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "forges"));

    @Override
    public Answer next(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        if (player.level() != overworld) {
            return Answer.nothing(Component.translatable("guide.doomforge.other_dimension"));
        }
        if (!player.server.getWorldData().worldGenOptions().generateStructures()) {
            return Answer.nothing(Component.translatable("guide.doomforge.no_structures"));
        }
        PlayerProgress progress = ProgressAttachments.of(player);
        Optional<BlockPos> found = StructureSearch.nearest(overworld, FORGES, player.blockPosition(), RANGE,
                progress.forges().stream().filter(f -> f.dimension() == overworld.dimension()).map(GlobalPos::pos).toList());
        return found.map(pos -> Answer.to(Component.translatable("guide.doomforge.forge"),
                GlobalPos.of(overworld.dimension(), pos)))
                .orElseGet(() -> Answer.nothing(Component.translatable("guide.doomforge.no_forge", RANGE)));
    }
}
