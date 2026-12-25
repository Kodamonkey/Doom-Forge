package dev.doomforge.deep;

import dev.doomforge.deep.net.DeepNetwork;
import dev.doomforge.progress.Progress;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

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
        HallRules.register(NeoForge.EVENT_BUS);
    }
}
