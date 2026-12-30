package dev.doomforge.saga;

import dev.doomforge.DoomForge;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.rival.RivalRecord;
import dev.doomforge.saga.core.Page;
import dev.doomforge.saga.core.Past;
import dev.doomforge.saga.core.PlayerSaga;
import dev.doomforge.saga.core.Section;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Each player's {@link PlayerSaga}, the only record that the saga keeps of them: saved, kept on death and sent to its
 * owner only. Whoever needs to save something more of a player adds a section or a name to it and never a record of
 * its own.
 */
public final class SagaRecord {
    static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    private static final StreamCodec<RegistryFriendlyByteBuf, PlayerSaga> STREAM_CODEC =
            ByteBufCodecs.COMPOUND_TAG.map(tag -> PlayerSaga.read(Pages.read(tag)), saga -> Pages.write(saga.write())).cast();

    public static final Supplier<AttachmentType<PlayerSaga>> DATA = REGISTRY.register("saga",
            () -> AttachmentType.builder(() -> PlayerSaga.NONE).serialize(new Disk()).copyOnDeath()
                    .sync((holder, to) -> holder == to, STREAM_CODEC).build());

    private SagaRecord() {
    }

    /**
     * {@link PlayerSaga#NONE} for whoever the saga has not met; asking does not make them a record. On a client, only
     * the local player's is true.
     */
    public static PlayerSaga of(Player player) {
        PlayerSaga saga = player.getExistingDataOrNull(DATA);
        return saga == null ? PlayerSaga.NONE : saga;
    }

    /**
     * Meets the player if it had not, and changes their record. The only way to. Their client hears of it at once. While
     * the saga is off it does nothing.
     */
    public static void change(ServerPlayer player, UnaryOperator<PlayerSaga> change) {
        if (!SagaConfig.enabled()) {
            return;
        }
        PlayerSaga before = of(player);
        PlayerSaga now = change.apply(before.open() ? before : PlayerSaga.begin(hasPast(player)));
        if (now != before) {
            player.setData(DATA, now);
        }
    }

    /** Makes their record if they have none, from what the first version saved of them. Again, it changes nothing. */
    static void open(ServerPlayer player) {
        if (!of(player).open()) {
            change(player, saga -> saga);
        }
    }

    private static boolean hasPast(ServerPlayer player) {
        PlayerProgress progress = ProgressAttachments.of(player);
        return Past.of(progress.state(), progress.forges().size(),
                RivalRecord.of(player).victories().values().stream().mapToInt(Integer::intValue).sum(),
                DeepAttachments.of(player).victories(), player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)));
    }

    private static final class Disk implements IAttachmentSerializer<CompoundTag, PlayerSaga> {
        @Override
        public PlayerSaga read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider registries) {
            Page whole = Pages.read(tag);
            List<Section> damaged = PlayerSaga.damaged(whole);
            if (!damaged.isEmpty()) {
                DoomForge.LOGGER.warn("The saga of {} has parts that cannot be read and begin again: {}", holder, damaged);
            }
            return PlayerSaga.read(whole);
        }

        /** Null, which writes nothing, for whoever the saga has not met. */
        @Override
        public CompoundTag write(PlayerSaga saga, HolderLookup.Provider registries) {
            return saga.open() ? Pages.write(saga.write()) : null;
        }
    }
}
