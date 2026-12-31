package dev.doomforge.rival;

import dev.doomforge.grave.GraveRules;
import dev.doomforge.story.StoryRunner;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** The rune knight, the renegade arcanist, the three guardians and Clavo. */
public final class RivalModule {
    private RivalModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        RivalEntities.touch();
        RivalEntities.REGISTRY.register(modBus);
        GormEntities.register(modBus);
        RivalRecord.REGISTRY.register(modBus);
        modBus.addListener(RivalEntities::onAttributes);
        modBus.addListener(RivalEntities::onPlacements);

        GraveRules.register(new Revenge.Epitaph());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Revenge::onDeath);
        NeoForge.EVENT_BUS.addListener(Revenge::onLogin);
        NeoForge.EVENT_BUS.addListener(Revenge::onRespawn);
        NeoForge.EVENT_BUS.addListener(RivalSpawner::onPlayerTick);

        StoryRunner.place(ClavoBridge.spot());
        NeoForge.EVENT_BUS.addListener(ClavoBridge::onServerTick);
        NeoForge.EVENT_BUS.addListener(ClavoBridge::onServerStopping);
        NeoForge.EVENT_BUS.addListener(ClavoBridge::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(ClavoBridge::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, ClavoBridge::onInteract);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Clavo::onDamage);
    }
}
