package dev.doomforge.progress.net;

import dev.doomforge.DoomForge;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: something chosen in the forge's screen. All of it is a claim that the server checks.
 *
 * @param action null when the wire value was out of range; the server ignores it
 * @param forge  the forge the player is at; not looked at by the creative buttons nor by the guide
 * @param arg    the ability's or the lesson's ordinal, the slot of the weapon, or a spell and its quick key
 * @param target where to travel
 */
public record ForgeRequestPayload(Action action, BlockPos forge, int arg, Optional<GlobalPos> target)
        implements CustomPacketPayload {
    /** Sent by ordinal: only ever append values. */
    public enum Action { LEARN, MELT, TEMPER, TRAVEL, DESCEND, LEARN_ALL, FORGET_ALL, WHAT_NEXT, QUICK_SPELL, TRY, LESSON, KNOW_LESSON }

    public static final Type<ForgeRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "forge_request"));

    private static final StreamCodec<ByteBuf, Optional<GlobalPos>> TARGET =
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC);

    public static final StreamCodec<RegistryFriendlyByteBuf, ForgeRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.action == null ? -1 : p.action.ordinal());
                buf.writeBlockPos(p.forge);
                buf.writeVarInt(p.arg);
                TARGET.encode(buf, p.target);
            },
            buf -> {
                int action = buf.readVarInt();
                Action[] all = Action.values();
                return new ForgeRequestPayload(action >= 0 && action < all.length ? all[action] : null,
                        buf.readBlockPos(), buf.readVarInt(), TARGET.decode(buf));
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
