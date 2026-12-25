package dev.doomforge.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;

/** The last firm ground a player stood on, for whoever falls where nothing can be picked up. */
final class Footing {
    /** Never fails: every field may be missing. */
    private static final Codec<Footing> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).lenientOptionalFieldOf("dimension")
                    .forGetter(f -> Optional.ofNullable(f.dimension)),
            BlockPos.CODEC.lenientOptionalFieldOf("block", BlockPos.ZERO).forGetter(f -> f.block),
            Codec.DOUBLE.lenientOptionalFieldOf("y", 0.0).forGetter(f -> f.y)
    ).apply(i, (dimension, block, y) -> new Footing(dimension.orElse(null), block, y)));

    @Nullable
    private ResourceKey<Level> dimension;
    /** What held them, and how high its top was. */
    private BlockPos block;
    private double y;

    private Footing(@Nullable ResourceKey<Level> dimension, BlockPos block, double y) {
        this.dimension = dimension;
        this.block = block;
        this.y = y;
    }

    static AttachmentType<Footing> type() {
        return AttachmentType.builder(() -> new Footing(null, BlockPos.ZERO, 0)).serialize(CODEC).build();
    }

    /** Once a tick. */
    static void watch(ServerPlayer player) {
        if (!player.onGround() || player.isPassenger() || player.isInFluidType()
                || player.mainSupportingBlockPos.isEmpty()) {
            return;
        }
        Footing footing = player.getData(Graves.FOOTING);
        footing.dimension = player.level().dimension();
        footing.block = player.mainSupportingBlockPos.get();
        footing.y = player.getY();
    }

    /** Null when they have not stood anywhere yet. */
    @Nullable
    GraveSpot spot() {
        return dimension == null ? null : new GraveSpot(dimension, top(block, y), false);
    }

    /** Over the middle of the block, so that the stone does not stick into the wall beside it. */
    static Vec3 top(BlockPos block, double y) {
        return new Vec3(block.getX() + 0.5, y, block.getZ() + 0.5);
    }
}
