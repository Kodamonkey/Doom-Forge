package dev.doomforge.story;

import dev.doomforge.story.net.StoryNetwork;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** The scenes of the saga: who says what, where and to whom. */
public final class StoryModule {
    private StoryModule() {
    }

    /** Called once by {@code DoomForge}. */
    public static void register(IEventBus modBus) {
        modBus.addListener(StoryNetwork::register);
        NeoForge.EVENT_BUS.addListener(StoryRunner::onServerTick);
        NeoForge.EVENT_BUS.addListener(StoryRunner::onServerStopping);
        NeoForge.EVENT_BUS.addListener(StoryRunner::onServerStopped);
        NeoForge.EVENT_BUS.addListener(StoryRunner::onInteract);
        // Before any defence is spent on a blow that is not to land.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, StoryRunner::onDamage);
        // Last: something may still save them.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, StoryRunner::onDeath);
    }
}
