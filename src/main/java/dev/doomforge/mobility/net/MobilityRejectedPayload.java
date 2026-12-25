package dev.doomforge.mobility.net;

import dev.doomforge.DoomForge;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.RejectReason;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the request was refused. Carries the flight number the server received and
 * the server's charge counts. {@code move} or {@code reason} is null if the wire value was out of
 * range; a receiver must ignore such a message.
 */
public record MobilityRejectedPayload(MobilityMove move, RejectReason reason, int flight,
                                      int airJumpsUsed, int airDashesUsed, int wallJumpsUsed)
        implements CustomPacketPayload {
    public static final Type<MobilityRejectedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "mobility_rejected"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MobilityRejectedPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.move == null ? -1 : p.move.ordinal());
                buf.writeVarInt(p.reason == null ? -1 : p.reason.ordinal());
                buf.writeVarInt(p.flight);
                buf.writeVarInt(p.airJumpsUsed);
                buf.writeVarInt(p.airDashesUsed);
                buf.writeVarInt(p.wallJumpsUsed);
            },
            buf -> new MobilityRejectedPayload(
                    decode(MobilityMove.values(), buf.readVarInt()),
                    decode(RejectReason.values(), buf.readVarInt()),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    private static <E> E decode(E[] values, int ordinal) {
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
