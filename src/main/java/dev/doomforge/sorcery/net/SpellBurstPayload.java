package dev.doomforge.sorcery.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server to everyone who sees it: a short flash in the world. {@code kind} is null if the wire value was
 * out of range; a receiver must ignore such a message.
 *
 * @param facing where the ring of the flash looks
 * @param size   blocks of radius for Convergence, degrees of tilt for the cut, 1 for the rest
 */
public record SpellBurstPayload(Kind kind, Vec3 at, Vec3 facing, float size) implements CustomPacketPayload {
    /** Sent by ordinal: only ever append values. */
    public enum Kind {
        /** Convergence went through somebody. */
        PIERCE,
        /** Convergence came to its end. */
        COLLAPSE,
        /** Farness stopped a blow. */
        WARD,
        /** The cut of the Arcane Edge went through somebody. */
        CUT
    }

    public static final Type<SpellBurstPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "spell_burst"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpellBurstPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.kind == null ? -1 : p.kind.ordinal());
                buf.writeVec3(p.at);
                buf.writeVec3(p.facing);
                buf.writeFloat(p.size);
            },
            buf -> new SpellBurstPayload(decode(buf.readVarInt()), buf.readVec3(), buf.readVec3(), buf.readFloat()));

    private static Kind decode(int ordinal) {
        Kind[] kinds = Kind.values();
        return ordinal >= 0 && ordinal < kinds.length ? kinds[ordinal] : null;
    }

    /** To everyone who sees {@code source}, and to itself if it is a player. */
    public static void send(Entity source, Kind kind, Vec3 at, Vec3 facing, float size) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(source, new SpellBurstPayload(kind, at, facing, size));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
