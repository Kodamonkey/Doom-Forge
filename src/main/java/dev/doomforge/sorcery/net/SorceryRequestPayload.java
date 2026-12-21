package dev.doomforge.sorcery.net;

import dev.doomforge.DoomForge;
import dev.doomforge.sorcery.core.Spell;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "start charging" or "cast this spell". {@code action} or {@code spell} is null
 * when the wire value was out of range; the server ignores such requests. The aim and the charge are
 * claims: the server validates both.
 */
public record SorceryRequestPayload(SorceryAction action, Spell spell, int chargeTicks,
                                    float aimX, float aimY, float aimZ) implements CustomPacketPayload {
    public static final Type<SorceryRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "sorcery_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SorceryRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.action == null ? -1 : p.action.ordinal());
                buf.writeVarInt(p.spell == null ? -1 : p.spell.ordinal());
                buf.writeVarInt(p.chargeTicks);
                buf.writeFloat(p.aimX);
                buf.writeFloat(p.aimY);
                buf.writeFloat(p.aimZ);
            },
            buf -> new SorceryRequestPayload(
                    decode(SorceryAction.values(), buf.readVarInt()),
                    decode(Spell.values(), buf.readVarInt()),
                    buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

    private static <E> E decode(E[] values, int ordinal) {
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
