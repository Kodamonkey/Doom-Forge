package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.Silence;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.StrikeOrder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "I pressed attack with a combo weapon".
 *
 * @param seq   numbers the press, so that a refusal can name it
 * @param order what the client made of it: which strike, how far in the combo (D-047) and whether it was on the beat.
 *              Null if the kind of strike was out of range; a receiver must refuse such a message
 * @param row   the row of the list of strikes that gave it, from 1; 0 without the new core
 * @param tick  when it was, by the client's own clock
 * @param after the press whose strike was in progress, which this one comes behind; 0 if none, or without the new core
 * @param foe   whom a silent strike is for, by entity number; {@link Silence#NOBODY} for any other
 */
public record ComboPressPayload(int seq, StrikeOrder order, int row, long tick, int after, int foe) implements CustomPacketPayload {
    public static final Type<ComboPressPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "combo_press"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ComboPressPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.seq);
                buf.writeVarInt(p.order.move().ordinal());
                buf.writeVarInt(p.order.place());
                buf.writeBoolean(p.order.timed());
                buf.writeVarInt(p.row);
                buf.writeVarLong(p.tick);
                buf.writeVarInt(p.after);
                buf.writeInt(p.foe);
            },
            buf -> new ComboPressPayload(buf.readVarInt(), order(buf), buf.readVarInt(), buf.readVarLong(), buf.readVarInt(), buf.readInt()));

    public ComboPressPayload(int seq, StrikeOrder order, int row, long tick, int after) {
        this(seq, order, row, tick, after, Silence.NOBODY);
    }

    /** Without the new core: {@code startOver} says that it leads to the first hit of the combo. */
    public ComboPressPayload(int seq, boolean startOver) {
        this(seq, new StrikeOrder(Move.CHAIN, startOver ? 0 : 1, false), 0, 0, ComboState.NO_PRESS);
    }

    public boolean startOver() {
        return order.place() == 0;
    }

    private static StrikeOrder order(RegistryFriendlyByteBuf buf) {
        int move = buf.readVarInt();
        int place = Math.max(0, buf.readVarInt());
        boolean timed = buf.readBoolean();
        return move >= 0 && move < Move.values().length ? new StrikeOrder(Move.values()[move], place, timed) : null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
