package dev.doomforge.mobility.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: "my hands hold no edge any more". */
public record LetGoPayload() implements CustomPacketPayload {
    public static final Type<LetGoPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "let_go"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LetGoPayload> STREAM_CODEC = StreamCodec.unit(new LetGoPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
