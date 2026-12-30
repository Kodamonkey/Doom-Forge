package dev.doomforge.folk;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** The people who come back. */
public final class FolkModule {
    private FolkModule() {
    }

    /** Called once by {@code DoomForge}. */
    public static void register(IEventBus modBus) {
        FolkEntities.REGISTRY.register(modBus);
        modBus.addListener(FolkEntities::onAttributes);
        NeoForge.EVENT_BUS.addListener(Folk::onServerTick);
        NeoForge.EVENT_BUS.addListener(Folk::onServerStopping);
        // After the scenes: a click passes a line before it asks for another.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Folk::onInteract);
    }
}
