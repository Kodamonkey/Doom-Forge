package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: "something in the air holds me, my plunge is over". One that gets to the ground is not told. */
public record PlungeEndPayload() implements CustomPacketPayload {
    public static final Type<PlungeEndPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "plunge_end"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlungeEndPayload> STREAM_CODEC =
            StreamCodec.unit(new PlungeEndPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
