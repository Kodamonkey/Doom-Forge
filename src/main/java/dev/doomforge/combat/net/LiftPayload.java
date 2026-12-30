package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server, with the new core: "the jump key came right after that press, and its strike is a lift".
 *
 * @param seq the press
 * @param foe whom it throws up, by entity number
 */
public record LiftPayload(int seq, int foe) implements CustomPacketPayload {
    public static final Type<LiftPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "lift"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LiftPayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.seq);
        buf.writeVarInt(p.foe);
    }, buf -> new LiftPayload(buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
