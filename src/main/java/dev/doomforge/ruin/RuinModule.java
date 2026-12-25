package dev.doomforge.ruin;

import dev.doomforge.ruin.foundry.FoundryModule;
import net.neoforged.bus.api.IEventBus;

/** Structures, the dungeon and the blocks that bring them to life. */
public final class RuinModule {
    private RuinModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        FoundryModule.register(modBus);
    }
}
