package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server, with the new core: "I know that I parried that blow". Sent at once, before anything the player does
 * with what it gives, so that it counts from the same moment on both sides.
 *
 * @param parry {@link GuardOutcomePayload#parry}
 */
public record ParryHeardPayload(int parry) implements CustomPacketPayload {
    public static final Type<ParryHeardPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "parry_heard"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ParryHeardPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.parry), buf -> new ParryHeardPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
