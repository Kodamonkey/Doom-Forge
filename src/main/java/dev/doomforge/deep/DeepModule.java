package dev.doomforge.deep;

import dev.doomforge.deep.net.DeepNetwork;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.core.EmberSource;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The Deep Forge and the last smith. */
public final class DeepModule {
    private DeepModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        DeepRegistry.register(modBus);
        modBus.addListener(DeepNetwork::register);
        Progress.setGate(new DeepDoor());

        NeoForge.EVENT_BUS.addListener(DeepHall::onLevelTick);
        NeoForge.EVENT_BUS.addListener(DeepHall::onServerStopped);
        NeoForge.EVENT_BUS.addListener(DeepModule::onLogin);
        HallRules.register(NeoForge.EVENT_BUS);
    }

    /** Whoever had beaten him when he still gave no embers. They are given once, however many times this happens. */
    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && DeepAttachments.of(player).victories() > 0) {
            Progress.award(player, EmberSource.VHAL);
        }
    }
}
