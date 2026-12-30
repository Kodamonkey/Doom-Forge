package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.core.Move;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client, with the new core: the press numbered {@code seq} did not give the strike that the client said, but
 * this one. The client changes the gesture and its times, never where the player is (D-030). Of a press that was kept it
 * always comes, for only the client knows what it became there; the same strike changes nothing.
 *
 * @param row   the row of the list of strikes that gave it on the server, from 1
 * @param move  null if it was out of range; a receiver must ignore such a message
 * @param place which hit of the combo it is, from 0
 * @param tick  when the press was, by the client's own clock: {@link ComboPressPayload#tick}, sent back
 */
public record ComboCorrectedPayload(int seq, int row, Move move, int place, long tick) implements CustomPacketPayload {
    public static final Type<ComboCorrectedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "combo_corrected"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ComboCorrectedPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.seq);
                buf.writeVarInt(p.row);
                buf.writeVarInt(p.move.ordinal());
                buf.writeVarInt(p.place);
                buf.writeVarLong(p.tick);
            },
            buf -> new ComboCorrectedPayload(buf.readVarInt(), buf.readVarInt(), move(buf.readVarInt()), buf.readVarInt(),
                    buf.readVarLong()));

    private static Move move(int ordinal) {
        return ordinal >= 0 && ordinal < Move.values().length ? Move.values()[ordinal] : null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
