package dev.doomforge.progress.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server to client: something worth telling this player. {@code REFUSED} is the answer to what they just asked
 * for at a forge, in {@code title}. {@code HINT} is advice, told lower than the rest. {@code kind} is null when the wire value was out of range.
 */
public record NoticePayload(Kind kind, Component title, Component detail) implements CustomPacketPayload {
    /** Sent by ordinal: only ever append values. */
    public enum Kind { EMBER, SEAL, FORGE, PATH, REFUSED, HINT, GIFT }

    public static final Type<NoticePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "progress_notice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NoticePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.kind == null ? -1 : p.kind.ordinal());
                ComponentSerialization.STREAM_CODEC.encode(buf, p.title);
                ComponentSerialization.STREAM_CODEC.encode(buf, p.detail);
            },
            buf -> {
                int kind = buf.readVarInt();
                Kind[] all = Kind.values();
                return new NoticePayload(kind >= 0 && kind < all.length ? all[kind] : null,
                        ComponentSerialization.STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf));
            });

    public static void send(ServerPlayer player, Kind kind, Component title, Component detail) {
        PacketDistributor.sendToPlayer(player, new NoticePayload(kind, title, detail));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
