package dev.doomforge.foe;

import dev.doomforge.foe.net.FoeNetwork;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Blows that warn, turns in a group, staggers and what enemies notice. */
public final class FoeModule {
    private FoeModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        FoeAttachments.REGISTRY.register(modBus);
        FoeParticles.REGISTRY.register(modBus);
        modBus.addListener(FoeNetwork::register);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onTickPre);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onTickPost);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onJoin);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onKnockback);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, FoeListeners::onDamage);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onEnderTeleport);
        NeoForge.EVENT_BUS.addListener(SenseHooks::onServerTick);
        NeoForge.EVENT_BUS.addListener(SenseHooks::onServerStopped);
        NeoForge.EVENT_BUS.addListener(SenseHooks::onTickPre);
        NeoForge.EVENT_BUS.addListener(SenseHooks::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SenseHooks::onDamage);
        NeoForge.EVENT_BUS.addListener(SenseHooks::onStartTracking);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SenseHooks::onGameEvent);
        NeoForge.EVENT_BUS.addListener(GroundWave::onLevelTick);
        NeoForge.EVENT_BUS.addListener(GroundWave::onServerStopped);
    }
}
