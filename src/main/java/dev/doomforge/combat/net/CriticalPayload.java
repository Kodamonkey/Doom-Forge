package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "the attack button is still down and the streak is full". {@code seq} numbers it like a press
 * ({@link ComboPressPayload}); {@code instead} is the kept press whose place it takes, or 0.
 */
public record CriticalPayload(int seq, int instead) implements CustomPacketPayload {
    public static final Type<CriticalPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "critical"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CriticalPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.seq);
                buf.writeVarInt(p.instead);
            },
            buf -> new CriticalPayload(buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
