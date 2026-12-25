package dev.doomforge.deep;

import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Each player's {@link DeepDeeds}: saved, kept on death and sent to its owner only. */
public final class DeepAttachments {
    static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    private static final StreamCodec<RegistryFriendlyByteBuf, DeepDeeds> STREAM_CODEC =
            ByteBufCodecs.COMPOUND_TAG.map(DeepDeeds::read, DeepDeeds::write).cast();

    public static final Supplier<AttachmentType<DeepDeeds>> DEEDS = REGISTRY.register("deep_deeds",
            () -> AttachmentType.builder(() -> new DeepDeeds()).serialize(new Disk()).copyOnDeath()
                    .sync((holder, to) -> holder == to, STREAM_CODEC).build());

    private DeepAttachments() {
    }

    /** On a client, only the local player's is true. */
    public static DeepDeeds of(Player player) {
        return player.getData(DEEDS);
    }

    /** As it is saved. */
    public static DeepDeeds read(CompoundTag tag) {
        return DeepDeeds.read(tag);
    }

    static void sync(Player player) {
        player.syncData(DEEDS);
    }

    private static final class Disk implements IAttachmentSerializer<CompoundTag, DeepDeeds> {
        @Override
        public DeepDeeds read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider registries) {
            return DeepDeeds.read(tag);
        }

        @Override
        public CompoundTag write(DeepDeeds deeds, HolderLookup.Provider registries) {
            return deeds.write();
        }
    }
}
