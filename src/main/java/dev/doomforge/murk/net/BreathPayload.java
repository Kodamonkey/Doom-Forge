package dev.doomforge.murk.net;

import dev.doomforge.DoomForge;
import dev.doomforge.murk.core.BreathKey.Action;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: what the key of the breath asks for. A value that does not exist asks for nothing. */
public record BreathPayload(Action action) implements CustomPacketPayload {
    public static final Type<BreathPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "breath"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BreathPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, payload -> payload.action.ordinal(), BreathPayload::of);

    private static BreathPayload of(int ordinal) {
        Action[] all = Action.values();
        return new BreathPayload(ordinal >= 0 && ordinal < all.length ? all[ordinal] : Action.NONE);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
