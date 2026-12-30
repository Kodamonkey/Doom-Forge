package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: the answer to {@link DelayAskPayload}.
 *
 * @param tick when it leaves, by the client's own clock
 */
public record DelayAnswerPayload(int number, long tick) implements CustomPacketPayload {
    public static final Type<DelayAnswerPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "delay_answer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DelayAnswerPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.number);
                buf.writeVarLong(p.tick);
            },
            buf -> new DelayAnswerPayload(buf.readVarInt(), buf.readVarLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
