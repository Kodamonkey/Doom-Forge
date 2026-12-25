package dev.doomforge.grave;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** What a dead player leaves, kept together. */
public final class GraveModule {
    private GraveModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        Graves.REGISTRY.register(modBus);
        // Last of all, so that what other mods add to a death, or keep from it, is already settled.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, GraveMaker::onDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, GraveMaker::onExperienceDrop);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, GraveMaker::onDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, GraveMaker::onToss);
        NeoForge.EVENT_BUS.addListener(GraveKeeper::onTick);
        NeoForge.EVENT_BUS.addListener(GraveKeeper::onRespawn);
    }
}
