package dev.doomforge.foe.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: how much this enemy knows of the player who gets it. Only when that changes.
 *
 * @param step  {@link dev.doomforge.foe.core.Awareness#step}
 * @param spent {@link dev.doomforge.foe.Alertness#spent}
 */
public record SensePayload(int mob, int step, boolean spent) implements CustomPacketPayload {
    public static final Type<SensePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "sense"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SensePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.mob).writeByte(p.step).writeBoolean(p.spent), buf -> new SensePayload(buf.readVarInt(), buf.readByte(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
