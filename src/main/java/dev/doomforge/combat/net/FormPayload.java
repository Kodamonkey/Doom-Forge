package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.core.twinblades.Form;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "I pressed attack from behind the guard, and this form began".
 *
 * @param seq  numbers the press together with those of {@link ComboPressPayload}, so that a refusal can name it
 * @param form null if it was out of range; a receiver must refuse such a message
 */
public record FormPayload(int seq, Form form) implements CustomPacketPayload {
    public static final Type<FormPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "form"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FormPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.seq);
                buf.writeVarInt(p.form.ordinal());
            },
            buf -> new FormPayload(buf.readVarInt(), decode(buf.readVarInt())));

    private static Form decode(int ordinal) {
        Form[] forms = Form.values();
        return ordinal >= 0 && ordinal < forms.length ? forms[ordinal] : null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
