package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "I pressed attack with a combo weapon". {@code seq} numbers the press, so that a
 * refusal can name it; {@code startOver} says that it leads to the first hit of the combo (D-047).
 */
public record ComboPressPayload(int seq, boolean startOver) implements CustomPacketPayload {
    public static final Type<ComboPressPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "combo_press"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ComboPressPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.seq);
                buf.writeBoolean(p.startOver);
            },
            buf -> new ComboPressPayload(buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
