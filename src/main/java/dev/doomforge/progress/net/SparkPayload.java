package dev.doomforge.progress.net;

import dev.doomforge.DoomForge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: a spark leaves this player's hand towards {@code target}. */
public record SparkPayload(BlockPos target) implements CustomPacketPayload {
    public static final Type<SparkPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "guide_spark"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SparkPayload> STREAM_CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, SparkPayload::target, SparkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
