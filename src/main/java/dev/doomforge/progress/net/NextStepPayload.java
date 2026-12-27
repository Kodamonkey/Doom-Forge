package dev.doomforge.progress.net;

import dev.doomforge.DoomForge;
import dev.doomforge.guide.core.NextStep;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: what the quick guide cannot know by itself.
 *
 * @param step  what comes next for this player, by the rule of the guide ember: only the server knows which forges still
 *              burn. Null when the wire value was out of range
 * @param keeps whoever dies in this world loses nothing: clients are not told the rules of a world
 */
public record NextStepPayload(NextStep step, boolean keeps) implements CustomPacketPayload {
    public static final Type<NextStepPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "next_step"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NextStepPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.step == null ? -1 : p.step.ordinal());
                buf.writeBoolean(p.keeps);
            },
            buf -> {
                int step = buf.readVarInt();
                NextStep[] all = NextStep.values();
                return new NextStepPayload(step >= 0 && step < all.length ? all[step] : null, buf.readBoolean());
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
