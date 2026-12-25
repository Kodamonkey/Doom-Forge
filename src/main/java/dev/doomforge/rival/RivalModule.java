package dev.doomforge.rival;

import dev.doomforge.grave.GraveRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** The rune knight, the renegade arcanist and the three guardians. */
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
    }
}
