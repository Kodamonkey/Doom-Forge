package dev.doomforge.progress;

import dev.doomforge.gear.GearTab;
import dev.doomforge.progress.net.ProgressNetwork;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** Embers, the tree, the forges, the flask and tempering. */
public final class ProgressModule {
    private ProgressModule() {
    }

    /** Called once by {@code DoomForge}: registries and mod bus listeners on {@code modBus}, the rest on the game bus. */
    public static void register(IEventBus modBus) {
        ProgressRegistry.register(modBus);
        Abilities.register();
        modBus.addListener(ProgressNetwork::register);
        modBus.addListener(ProgressModule::fillTab);

        NeoForge.EVENT_BUS.addListener(Keepsakes::onLogin);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Keepsakes::onDeath);
        // After NeoForge's own listener, which copies the attachments of the dead player.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Keepsakes::onClone);
        NeoForge.EVENT_BUS.addListener(EmberFlaskItem::onDamage);
        NeoForge.EVENT_BUS.addListener(Forges::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(Tempers::onAttributes);
        NeoForge.EVENT_BUS.addListener(Tempers::onEquipmentChange);
        NeoForge.EVENT_BUS.addListener(Tempers::onTooltip);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(GearTab.TAB.getKey())) {
            event.accept(ProgressRegistry.FORGE_ITEM);
            event.accept(ProgressRegistry.EMBER_FLASK);
            event.accept(ProgressRegistry.GUIDE_EMBER);
        }
    }
}
