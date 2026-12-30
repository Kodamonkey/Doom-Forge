package dev.doomforge.place.net;

import dev.doomforge.DoomForge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: take me out of here. */
public record LeavePlacePayload() implements CustomPacketPayload {
    public static final Type<LeavePlacePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "leave_place"));
    public static final StreamCodec<ByteBuf, LeavePlacePayload> STREAM_CODEC = StreamCodec.unit(new LeavePlacePayload());

    @Override
    public Type<LeavePlacePayload> type() {
        return TYPE;
    }
}
