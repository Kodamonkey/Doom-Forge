package dev.doomforge.mobility.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: "I jumped just off an edge", with the new core. Minecraft only notices the jumps that leave the ground. */
public record LateJumpPayload() implements CustomPacketPayload {
    public static final Type<LateJumpPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "late_jump"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LateJumpPayload> STREAM_CODEC =
            StreamCodec.unit(new LateJumpPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
