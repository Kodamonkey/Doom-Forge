package dev.doomforge.candle;

import dev.doomforge.config.CandleConfig;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/** The soldiers of the candle. Nobody places them in the world yet: whoever does asks {@link CandleConfig#enabled} first. */
public final class CandleModule {
    private CandleModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        CandleEntities.REGISTRY.register(modBus);
        CandleItems.REGISTRY.register(modBus);
        modBus.addListener(CandleEntities::attributes);
        modBus.addListener(CandleEntities::placements);
        modBus.addListener(CandleItems::fillTabs);
        NeoForge.EVENT_BUS.addListener(CandleModule::onSpawn);
    }

    /** The off switch of each one. Somebody who asks for it by hand still gets it. */
    private static void onSpawn(FinalizeSpawnEvent event) {
        MobSpawnType how = event.getSpawnType();
        if (event.getEntity() instanceof CandleSoldier soldier && how != MobSpawnType.COMMAND && how != MobSpawnType.SPAWN_EGG
                && how != MobSpawnType.DISPENSER && !CandleConfig.enabled(soldier.soldier())) {
            event.setSpawnCancelled(true);
        }
    }
}
