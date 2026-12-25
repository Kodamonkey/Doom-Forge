package dev.doomforge.ruin;

import dev.doomforge.ruin.foundry.FoundryModule;
import dev.doomforge.ruin.net.RuinNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Structures, the dungeon and the blocks that bring them to life. */
public final class RuinModule {
    private RuinModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        RuinRegistry.register(modBus);
        modBus.addListener(RuinNetwork::register);
        NeoForge.EVENT_BUS.addListener(RuinCommand::onRegisterCommands);
        FoundryModule.register(modBus);
    }
}
