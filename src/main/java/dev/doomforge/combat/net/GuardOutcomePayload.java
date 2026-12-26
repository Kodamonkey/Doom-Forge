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
 *            arrive when the client is already in the next hit. For a parry with the new core, the last strike or form
 *            that had begun on the server by then
 * @param by    id of whoever was parried or dodged, or -1
 * @param parry with the new core, the number of the parry, which the client answers with {@link ParryHeardPayload}
 */
public record GuardOutcomePayload(Outcome outcome, int ticks, int seq, int by, int parry) implements CustomPacketPayload {
    public enum Outcome {
        BLOCKED,
        PARRIED,
        /** The guard gave way, for {@code ticks}. */
        BROKEN,
        /** The player's hit bounced off a guard; {@code ticks} are added to its recovery. */
        BOUNCED,
        /** The player's hit was parried; besides, no guard and barely any walking for {@code ticks}. */
        CUT,
        /** With the new core, their last dash took them out of a blow at the last moment. */
        STEPPED,
        /** Their dash took them through a blow. Only for whoever can answer it with a counter. */
        DODGED
    }

    public GuardOutcomePayload(Outcome outcome, int ticks, int seq, int by) {
        this(outcome, ticks, seq, by, 0);
    }

    public GuardOutcomePayload(Outcome outcome, int ticks, int seq) {
        this(outcome, ticks, seq, -1);
    }

    public static final Type<GuardOutcomePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "guard_outcome"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GuardOutcomePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.outcome);
                buf.writeVarInt(p.ticks);
                buf.writeVarInt(p.seq);
                buf.writeVarInt(p.by);
                buf.writeVarInt(p.parry);
            },
            buf -> new GuardOutcomePayload(buf.readEnum(Outcome.class), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
