package dev.doomforge.mobility.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server, with the new core: "if I touch the ground in this tick, I roll". Sent before the movement of every tick
 * for which that is true, so that the delay does not change what the press is worth.
 *
 * @param ago ticks since the press
 */
public record LandingRollPayload(int ago, float dirX, float dirZ) implements CustomPacketPayload {
    public static final Type<LandingRollPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "landing_roll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LandingRollPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.ago);
        buf.writeFloat(p.dirX);
        buf.writeFloat(p.dirZ);
    }, buf -> new LandingRollPayload(buf.readVarInt(), buf.readFloat(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
