package dev.doomforge.foe.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: this enemy has taken the face-off of the player who gets it, or that is over. */
public record FaceOffPayload(int mob, boolean on) implements CustomPacketPayload {
    public static final Type<FaceOffPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "face_off"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FaceOffPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.mob).writeBoolean(p.on), buf -> new FaceOffPayload(buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
