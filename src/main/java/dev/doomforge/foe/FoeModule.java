package dev.doomforge.foe;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Blows that warn, turns in a group and staggers. */
public final class FoeModule {
    private FoeModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        FoeAttachments.REGISTRY.register(modBus);
        FoeParticles.REGISTRY.register(modBus);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onTickPre);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onTickPost);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onJoin);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onKnockback);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, FoeListeners::onDamage);
        NeoForge.EVENT_BUS.addListener(FoeListeners::onEnderTeleport);
        NeoForge.EVENT_BUS.addListener(GroundWave::onLevelTick);
        NeoForge.EVENT_BUS.addListener(GroundWave::onServerStopped);
    }
}
