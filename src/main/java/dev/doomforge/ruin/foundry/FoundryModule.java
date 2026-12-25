package dev.doomforge.ruin.foundry;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** The sunken foundry: its layout, its rooms and its machines. */
public final class FoundryModule {
    private FoundryModule() {
    }

    public static void register(IEventBus modBus) {
        FoundryBlocks.register(modBus);
        FoundryWorldgen.register(modBus);

        // Last of all, when nobody is going to save the guardian any more.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HallWatch::onDeath);
        NeoForge.EVENT_BUS.addListener(FoundryCommand::onRegisterCommands);
    }
}
