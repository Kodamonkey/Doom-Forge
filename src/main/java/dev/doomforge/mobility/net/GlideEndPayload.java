package dev.doomforge.mobility.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: "my wings are closed". Opening them is a {@link MobilityRequestPayload}. */
public record GlideEndPayload() implements CustomPacketPayload {
    public static final Type<GlideEndPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "glide_end"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GlideEndPayload> STREAM_CODEC =
            StreamCodec.unit(new GlideEndPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
