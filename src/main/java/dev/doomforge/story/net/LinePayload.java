package dev.doomforge.story.net;

import dev.doomforge.DoomForge;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server to client: somebody says something to this player, in place of whatever was being said.
 *
 * @param ticks   for how long; 0, nobody speaks any more
 * @param speaker the entity that says it, or -1 for a voice without a body
 */
public record LinePayload(Component name, Component words, int ticks, int speaker) implements CustomPacketPayload {
    private static final int NOBODY = -1;
    private static final LinePayload HUSH = new LinePayload(Component.empty(), Component.empty(), 0, NOBODY);

    public static final Type<LinePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "story_line"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LinePayload> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, LinePayload::name, ComponentSerialization.STREAM_CODEC, LinePayload::words,
            ByteBufCodecs.VAR_INT, LinePayload::ticks, ByteBufCodecs.VAR_INT, LinePayload::speaker, LinePayload::new);

    public static void say(ServerPlayer to, Component name, Component words, int ticks, @Nullable Entity speaker) {
        PacketDistributor.sendToPlayer(to, new LinePayload(name, words, ticks, speaker == null ? NOBODY : speaker.getId()));
    }

    public static void hush(ServerPlayer to) {
        PacketDistributor.sendToPlayer(to, HUSH);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
