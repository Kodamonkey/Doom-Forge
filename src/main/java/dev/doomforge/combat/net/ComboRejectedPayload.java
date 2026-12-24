package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the press numbered {@code seq} was refused; the client drops only what it caused. */
public record ComboRejectedPayload(int seq) implements CustomPacketPayload {
    public static final Type<ComboRejectedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "combo_rejected"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ComboRejectedPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.seq),
            buf -> new ComboRejectedPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
