package dev.doomforge.progress.net;

import dev.doomforge.DoomForge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: open the screen of the forge being used, after a moment. */
public record OpenForgePayload(BlockPos forge, int delayTicks) implements CustomPacketPayload {
    public static final Type<OpenForgePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "open_forge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenForgePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenForgePayload::forge,
            ByteBufCodecs.VAR_INT, OpenForgePayload::delayTicks,
            OpenForgePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
