package dev.doomforge.progress.net;

import dev.doomforge.DoomForge;
import dev.doomforge.guide.core.NextStep;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: what comes next for this player, by the rule of the guide ember. Only the server knows which
 * forges still burn. {@code step} is null when the wire value was out of range.
 */
public record NextStepPayload(NextStep step) implements CustomPacketPayload {
    public static final Type<NextStepPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "next_step"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NextStepPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeVarInt(p.step == null ? -1 : p.step.ordinal()),
            buf -> {
                int step = buf.readVarInt();
                NextStep[] all = NextStep.values();
                return new NextStepPayload(step >= 0 && step < all.length ? all[step] : null);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
