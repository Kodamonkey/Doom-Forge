package dev.doomforge.saga;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.saga.core.Act;
import dev.doomforge.saga.core.ActLog;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The one notice of what each player has just done. Whoever counts strikes, parries or spells listens here and does not
 * count on its own. Only the server tells, and only with the saga on. {@link Doing} is what finds out.
 */
public final class Acts {
    private static final List<BiConsumer<ServerPlayer, Act>> LISTENERS = new CopyOnWriteArrayList<>();
    /** Never saved: it is about the last five minutes. */
    public static final Supplier<AttachmentType<ActLog>> LOG = SagaRecord.REGISTRY.register("act_log",
            () -> AttachmentType.builder(() -> new ActLog()).build());

    private Acts() {
    }

    /** Loads the class, and with it what it registers. */
    static void register() {
    }

    /**
     * For other parts of the mod. Register once, while the mod loads. It may be called in the middle of a blow, and an act
     * that takes some time may be told after a later one: go by its tick.
     */
    public static void listen(BiConsumer<ServerPlayer, Act> listener) {
        LISTENERS.add(listener);
    }

    /** They have done this. Once for each act. */
    public static void on(ServerPlayer player, Act act) {
        if (!SagaConfig.enabled()) {
            return;
        }
        player.getData(LOG).add(act, player.level().getGameTime());
        LISTENERS.forEach(listener -> listener.accept(player, act));
    }

    /** What has served them the most times in the last 6000 ticks. */
    public static Optional<Act.Kind> favourite(ServerPlayer player) {
        ActLog log = player.getExistingDataOrNull(LOG);
        return log == null ? Optional.empty() : log.favourite(player.level().getGameTime());
    }

    /** Dying does not change what they like. */
    static void onClone(PlayerEvent.Clone event) {
        ActLog log = event.getOriginal().getExistingDataOrNull(LOG);
        if (log != null) {
            event.getEntity().setData(LOG, log);
        }
    }
}
