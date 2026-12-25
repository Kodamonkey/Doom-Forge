package dev.doomforge.grave;

import net.neoforged.bus.api.IEventBus;

/** What a dead player leaves, kept together. */
public final class GraveModule {
    private GraveModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
    }
}
