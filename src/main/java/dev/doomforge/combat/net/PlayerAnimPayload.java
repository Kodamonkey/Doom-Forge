package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to the other clients: that player starts this clip, or stops the current one if {@code clip} is empty. */
public record PlayerAnimPayload(int entityId, String clip, int contactTick, int durationTicks)
        implements CustomPacketPayload {
    private static final int MAX_NAME = 64;

    public static final Type<PlayerAnimPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "player_anim"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerAnimPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeUtf(p.clip, MAX_NAME);
                buf.writeVarInt(p.contactTick);
                buf.writeVarInt(p.durationTicks);
            },
            buf -> new PlayerAnimPayload(buf.readVarInt(), buf.readUtf(MAX_NAME), buf.readVarInt(), buf.readVarInt()));

    public static PlayerAnimPayload stop(int entityId) {
        return new PlayerAnimPayload(entityId, "", 0, 1);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
