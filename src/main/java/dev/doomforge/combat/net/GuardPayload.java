package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: what the guard button has just done.
 *
 * @param tick when it was, by the client's own clock
 */
public record GuardPayload(Change change, long tick) implements CustomPacketPayload {
    public enum Change {
        /** Pressed with the hands free: it may parry. */
        PRESS,
        /** Still down now that the hands are free again: the guard comes back and does not parry. */
        HOLD,
        RELEASE
    }

    public static final Type<GuardPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "guard"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GuardPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.change);
                buf.writeVarLong(p.tick);
            },
            buf -> new GuardPayload(buf.readEnum(Change.class), buf.readVarLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
