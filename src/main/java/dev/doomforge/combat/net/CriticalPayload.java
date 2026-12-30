package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.core.AskedOpenings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "my critical starts now", with the button still down and the streak full or, with the new core, on
 * somebody open.
 *
 * @param seq     numbers it like a press ({@link ComboPressPayload})
 * @param instead the kept press whose place it takes, or 0
 * @param open    id of whoever is open and it is for, or {@link #NOBODY}
 * @param since   when the server told of that opening, which tells it from the next one, or {@link AskedOpenings#GUESSED}
 *                if the player has just parried and has not heard of it yet
 */
public record CriticalPayload(int seq, int instead, int open, long since) implements CustomPacketPayload {
    public static final int NOBODY = -1;

    public static final Type<CriticalPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "critical"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CriticalPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.seq);
                buf.writeVarInt(p.instead);
                buf.writeInt(p.open);
                buf.writeVarLong(p.since);
            },
            buf -> new CriticalPayload(buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readVarLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
