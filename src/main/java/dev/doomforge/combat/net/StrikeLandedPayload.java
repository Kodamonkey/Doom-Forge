package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "that strike has landed here, and now I cut it short". Sent right before the guard or the dash that
 * cuts it: on a server that is a tick behind, the strike would stop before its contact and hurt nobody.
 *
 * @param seq the press that began the strike
 */
public record StrikeLandedPayload(int seq) implements CustomPacketPayload {
    public static final Type<StrikeLandedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "strike_landed"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StrikeLandedPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.seq), buf -> new StrikeLandedPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
