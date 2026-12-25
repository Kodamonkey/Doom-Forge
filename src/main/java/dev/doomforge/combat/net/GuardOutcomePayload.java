package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.core.ComboState;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: how a blow on this player's guard, or this player's own blow on another's, turned out.
 *
 * @param seq the press that started the player's hit that was stopped, or {@link ComboState#NO_PRESS}. The news may
 *            arrive when the client is already in the next hit
 */
public record GuardOutcomePayload(Outcome outcome, int ticks, int seq) implements CustomPacketPayload {
    public enum Outcome {
        BLOCKED,
        PARRIED,
        /** The guard gave way, for {@code ticks}. */
        BROKEN,
        /** The player's hit bounced off a guard; {@code ticks} are added to its recovery. */
        BOUNCED,
        /** The player's hit was parried; besides, no guard and barely any walking for {@code ticks}. */
        CUT
    }

    public static final Type<GuardOutcomePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "guard_outcome"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GuardOutcomePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.outcome);
                buf.writeVarInt(p.ticks);
                buf.writeVarInt(p.seq);
            },
            buf -> new GuardOutcomePayload(buf.readEnum(Outcome.class), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
