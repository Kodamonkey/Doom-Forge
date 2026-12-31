package dev.doomforge.combat.net;

import dev.doomforge.DoomForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the player who gets it has killed somebody in silence, and may go for the next one.
 *
 * @param death which one of this trail it is, from 1 to 3
 */
public record SilentKillPayload(int death) implements CustomPacketPayload {
    public static final Type<SilentKillPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "silent_kill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SilentKillPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(SilentKillPayload::new, SilentKillPayload::death).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
