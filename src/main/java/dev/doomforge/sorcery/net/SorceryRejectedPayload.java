package dev.doomforge.sorcery.net;

import dev.doomforge.DoomForge;
import dev.doomforge.sorcery.core.CastReject;
import dev.doomforge.sorcery.core.Spell;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the cast was refused. The corrected essence and cooldowns arrive separately,
 * through the attachment sync. {@code spell} or {@code reason} is null if the wire value was out of
 * range; a receiver must ignore such a message.
 */
public record SorceryRejectedPayload(Spell spell, CastReject reason) implements CustomPacketPayload {
    public static final Type<SorceryRejectedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "sorcery_rejected"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SorceryRejectedPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.spell == null ? -1 : p.spell.ordinal());
                buf.writeVarInt(p.reason == null ? -1 : p.reason.ordinal());
            },
            buf -> new SorceryRejectedPayload(
                    decode(Spell.values(), buf.readVarInt()),
                    decode(CastReject.values(), buf.readVarInt())));

    private static <E> E decode(E[] values, int ordinal) {
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
