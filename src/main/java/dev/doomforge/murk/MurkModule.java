package dev.doomforge.murk;

import dev.doomforge.murk.net.MurkNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/** The fog: where it is, what it does and what clears it. */
public final class MurkModule {
    private MurkModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        MurkAttachments.REGISTRY.register(modBus);
        MurkBlocks.register(modBus);
        modBus.addListener(MurkNetwork::register);
        modBus.addListener(MurkWorld::onConfig);

        NeoForge.EVENT_BUS.addListener(MurkWorld::onLoad);
        NeoForge.EVENT_BUS.addListener(MurkWorld::onStarting);
        NeoForge.EVENT_BUS.addListener(MurkWorld::onStopped);
        NeoForge.EVENT_BUS.addListener(MurkWorld::onServerTick);
        NeoForge.EVENT_BUS.addListener(MurkWorld::onLoggedIn);
        NeoForge.EVENT_BUS.addListener(MurkWorld::onRespawn);
        NeoForge.EVENT_BUS.addListener(MurkWorld::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(MurkBreath::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(HeldBreath::onAttack);
        NeoForge.EVENT_BUS.addListener(HeldBreath::onDamage);
        NeoForge.EVENT_BUS.addListener(MurkDwellers::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(MurkCommand::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new MurkSpawns()));
    }
}
