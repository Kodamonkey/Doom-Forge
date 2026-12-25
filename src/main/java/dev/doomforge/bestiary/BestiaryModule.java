package dev.doomforge.bestiary;

import dev.doomforge.config.BestiaryConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/** The common creatures of the fog and the ruins. */
public final class BestiaryModule {
    private BestiaryModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        BestiaryEntities.REGISTRY.register(modBus);
        BestiaryItems.REGISTRY.register(modBus);
        modBus.addListener(BestiaryEntities::attributes);
        modBus.addListener(BestiaryEntities::placements);
        modBus.addListener(BestiaryItems::fillTabs);
        NeoForge.EVENT_BUS.addListener(BestiaryModule::onSpawn);
    }

    /** The off switch of each one. Somebody who asks for it by hand still gets it. */
    private static void onSpawn(FinalizeSpawnEvent event) {
        MobSpawnType how = event.getSpawnType();
        if (event.getEntity() instanceof MurkCreature creature && how != MobSpawnType.COMMAND
                && how != MobSpawnType.SPAWN_EGG && how != MobSpawnType.DISPENSER
                && !BestiaryConfig.allows(BuiltInRegistries.ENTITY_TYPE.getKey(creature.getType()))) {
            event.setSpawnCancelled(true);
        }
    }
}
