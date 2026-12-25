package dev.doomforge.deep.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server to client: a moment of the fight that is told to the whole view. {@code kind} is null when the wire value was
 * out of range.
 *
 * @param text     what is written, if anything
 * @param strength how hard the ground shakes, from 0 to 1
 */
public record MomentPayload(Kind kind, Component text, float strength) implements CustomPacketPayload {
    /** Sent by ordinal: only ever append values. */
    public enum Kind {
        /** He wakes: his name. */
        NAME,
        /** The last sentence, and the light of the forge turns golden. */
        WORDS,
        SHAKE
    }

    public static final Type<MomentPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "deep_moment"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MomentPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.kind == null ? -1 : p.kind.ordinal());
                ComponentSerialization.STREAM_CODEC.encode(buf, p.text);
                buf.writeFloat(p.strength);
            },
            buf -> {
                int kind = buf.readVarInt();
                Kind[] all = Kind.values();
                return new MomentPayload(kind >= 0 && kind < all.length ? all[kind] : null,
                        ComponentSerialization.STREAM_CODEC.decode(buf), buf.readFloat());
            });

    private static final double FELT = 48;

    public static void name(ServerLevel level, Entity whose) {
        near(level, whose.position(), new MomentPayload(Kind.NAME, whose.getDisplayName(), 0));
    }

    public static void words(ServerLevel level, Component words) {
        PacketDistributor.sendToPlayersInDimension(level, new MomentPayload(Kind.WORDS, words, 0));
    }

    public static void shake(ServerLevel level, Vec3 at, float strength) {
        near(level, at, new MomentPayload(Kind.SHAKE, Component.empty(), strength));
    }

    private static void near(ServerLevel level, Vec3 at, MomentPayload moment) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, FELT, moment);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
