package dev.doomforge.path;

import dev.doomforge.deep.DeepVictory;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What ties the parts together: where the guide ember points, the places on the map, the advancements and the advice. */
public final class PathModule {
    private static final int HINT_EVERY = 10;
    private static final int LOOK_EVERY = 40;

    private PathModule() {
    }

    /** Called once by {@code DoomForge}, after the parts it ties. */
    public static void register(IEventBus modBus) {
        PlayerPath.REGISTRY.register(modBus);
        Deeds.REGISTRY.register(modBus);
        Progress.setGuide(new PathGuide());
        DeepVictory.listen(Deeds::onVictory);

        NeoForge.EVENT_BUS.addListener(PathGuide::onServerTick);
        NeoForge.EVENT_BUS.addListener(PathGuide::onServerStopping);
        NeoForge.EVENT_BUS.addListener(Surroundings::onServerStopped);
        NeoForge.EVENT_BUS.addListener(PathModule::onPlayerTick);
        // Once the other parts have put in order what is theirs.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, PathModule::onLogin);
        NeoForge.EVENT_BUS.addListener(Deeds::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(Hints::onDamage);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            int turn = player.tickCount + player.getId(); // Not everybody in the same tick.
            if (turn % HINT_EVERY == 0) {
                Hints.look(player);
            }
            if (turn % LOOK_EVERY == 0) {
                Surroundings.look(player);
            }
        }
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // Whoever had already learnt something before there was any advice does not need it.
        if (!player.hasData(PlayerPath.DATA) && !ProgressAttachments.of(player).state().known().isEmpty()) {
            player.setData(PlayerPath.DATA, PlayerPath.veteran());
        }
        player.syncData(PlayerPath.DATA);
        Deeds.onLogin(player);
    }
}
