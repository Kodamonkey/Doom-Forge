package dev.doomforge.mobility.net;

import dev.doomforge.DoomForge;
import dev.doomforge.mobility.core.MobilityMove;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "I performed this move". The direction is where a dash goes, or the way out of the wall of a
 * wall jump. {@code move} is null when the wire value was out of
 * range; the server ignores such requests.
 */
public record MobilityRequestPayload(MobilityMove move, float dirX, float dirZ, int flight)
        implements CustomPacketPayload {
    public static final Type<MobilityRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "mobility_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MobilityRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.move == null ? -1 : p.move.ordinal());
                buf.writeFloat(p.dirX);
                buf.writeFloat(p.dirZ);
                buf.writeVarInt(p.flight);
            },
            buf -> new MobilityRequestPayload(
                    decodeMove(buf.readVarInt()), buf.readFloat(), buf.readFloat(), buf.readVarInt()));

    private static MobilityMove decodeMove(int ordinal) {
        MobilityMove[] all = MobilityMove.values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
