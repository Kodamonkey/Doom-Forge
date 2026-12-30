package dev.doomforge.anim.net;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.BodyClips;
import dev.doomforge.anim.core.BodyHalf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to the other clients: one half of that player starts this clip, or stops it if it is still the one it plays.
 * The other half goes on with its own.
 *
 * @param clip          to stop, {@link #ANY} for whatever that half plays
 * @param durationTicks ticks the clip must take, or 0 for the time it was drawn for
 * @param offHand       the off hand makes the gesture: the clip is seen in a mirror
 */
public record PlayerAnimPayload(int entityId, BodyHalf half, String clip, boolean stop, int contactTick, int durationTicks,
                                boolean offHand) implements CustomPacketPayload {
    public static final String ANY = "";

    private static final int MAX_NAME = 64;

    public static final Type<PlayerAnimPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "player_anim"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerAnimPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeEnum(p.half);
                buf.writeUtf(p.clip, MAX_NAME);
                buf.writeBoolean(p.stop);
                buf.writeVarInt(p.contactTick);
                buf.writeVarInt(p.durationTicks);
                buf.writeBoolean(p.offHand);
            },
            buf -> new PlayerAnimPayload(buf.readVarInt(), buf.readEnum(BodyHalf.class), buf.readUtf(MAX_NAME),
                    buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    /** For the half that the clip is made for. */
    public PlayerAnimPayload(int entityId, String clip, boolean stop, int contactTick, int durationTicks, boolean offHand) {
        this(entityId, BodyClips.half(clip), clip, stop, contactTick, durationTicks, offHand);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
