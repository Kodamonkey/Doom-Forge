package dev.doomforge.progress;

import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Each player's {@link PlayerProgress}: saved, kept on death and sent to its owner only. On a client, only the
 * local player's is true; everybody else's reads as empty.
 *
 * <p>Sync replaces the client's object on every packet: never keep one between ticks.
 */
public final class ProgressAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    private static final StreamCodec<RegistryFriendlyByteBuf, PlayerProgress> STREAM_CODEC =
            ByteBufCodecs.COMPOUND_TAG.map(PlayerProgress::read, PlayerProgress::write).cast();

    public static final Supplier<AttachmentType<PlayerProgress>> PROGRESS = REGISTRY.register("progress",
            () -> AttachmentType.builder(() -> new PlayerProgress())
                    .serialize(new TagSerializer())
                    .copyOnDeath()
                    .sync((holder, to) -> holder == to, STREAM_CODEC)
                    .build());

    private ProgressAttachments() {
    }

    public static PlayerProgress of(Player player) {
        return player.getData(PROGRESS);
    }

    /** Call after changing anything of it on the server. */
    public static void sync(ServerPlayer player) {
        player.syncData(PROGRESS);
    }

    private static final class TagSerializer implements IAttachmentSerializer<CompoundTag, PlayerProgress> {
        @Override
        public PlayerProgress read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
            return PlayerProgress.read(tag);
        }

        @Override
        public CompoundTag write(PlayerProgress progress, HolderLookup.Provider provider) {
            return progress.write();
        }
    }
}
