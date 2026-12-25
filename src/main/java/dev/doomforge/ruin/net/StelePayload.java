package dev.doomforge.ruin.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The words of the stele that the player has just touched. */
public record StelePayload(String text) implements CustomPacketPayload {
    public static final Type<StelePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "stele"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StelePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), StelePayload::text, StelePayload::new);

    @Override
    public Type<StelePayload> type() {
        return TYPE;
    }
}
