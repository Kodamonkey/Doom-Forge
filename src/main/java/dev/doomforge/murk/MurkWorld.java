package dev.doomforge.murk;

import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.murk.core.MurkField;
import dev.doomforge.murk.net.MurkViewPayload;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The server's side of where the fog is: keeps {@link MurkData}, and tells everybody. */
public final class MurkWorld {
    /** The field of the world that is running. World generation reads it from other threads. */
    @Nullable
    private static volatile MurkField field;
    /** In place of the field, for tests and developers. Gone when the server stops. */
    @Nullable
    private static Blotch forced;
    private static volatile boolean configChanged;

    private MurkWorld() {
    }

    @Nullable
    static MurkField field() {
        return field;
    }

    private static MurkData data(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(MurkData.factory(overworld.getSharedSpawnPos()), MurkData.NAME);
    }

    static void change(MinecraftServer server, Predicate<MurkData> change) {
        MurkData data = data(server.overworld());
        if (change.test(data)) {
            data.setDirty();
            refresh(server);
        }
    }

    /** Puts one round blotch where it is told, or gives the world its own fog back with null. */
    public static void force(MinecraftServer server, @Nullable Blotch blotch) {
        forced = blotch;
        refresh(server);
    }

    /** Takes back the ending and every clearing. Nothing in the game does. */
    public static void reset(MinecraftServer server) {
        forced = null;
        change(server, data -> data.setGolden(false) | data.forgetClearings());
        refresh(server);
    }

    private static void refresh(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        MurkData data = data(overworld);
        MurkField now = field;
        if (now == null || !now.shape().equals(MurkConfig.shape())) {
            now = new MurkField(MurkField.seedOf(overworld.getSeed()), MurkConfig.shape(), data.spawn().getX() + 0.5,
                    data.spawn().getZ() + 0.5);
            field = now;
        }
        MurkView view = new MurkView(forced != null ? forced : now, data.clearings(), data.golden(),
                MurkConfig.enabled(), MurkConfig.breath());
        server.getAllLevels().forEach(level -> level.setData(MurkAttachments.VIEW, view));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, new MurkViewPayload(view));
        }
    }

    /**
     * Before any land is made, which is before the server says that it starts: structures ask where the fog is. Of a
     * new world the Overworld loads without a spawn, and it has one by the time the next level does.
     */
    static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            MinecraftServer server = level.getServer();
            if (level.dimension() == Level.OVERWORLD) {
                forget();
            }
            if (field == null && server.getWorldData().overworldData().isInitialized()) {
                refresh(server);
            }
        }
    }

    private static void forget() {
        field = null;
        forced = null;
    }

    /** All the levels exist by now. */
    static void onStarting(ServerStartingEvent event) {
        forget();
        refresh(event.getServer());
    }

    static void onStopped(ServerStoppedEvent event) {
        forget();
    }

    /** Arrives on the thread that watches the file. */
    static void onConfig(ModConfigEvent.Reloading event) {
        configChanged = true;
    }

    static void onServerTick(ServerTickEvent.Post event) {
        if (configChanged) {
            configChanged = false;
            refresh(event.getServer());
        }
    }

    static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        tell(event);
    }

    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        tell(event);
    }

    static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        tell(event);
    }

    private static void tell(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new MurkViewPayload(player.level().getData(MurkAttachments.VIEW)));
        }
    }
}
