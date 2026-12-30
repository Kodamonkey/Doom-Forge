package dev.doomforge.candle;

import dev.doomforge.DoomForge;
import dev.doomforge.gear.GearTab;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The eggs of the three. */
public final class CandleItems {
    static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(DoomForge.MOD_ID);

    public static final DeferredItem<Item> CANDLE_EGG = egg("candle", CandleEntities.CANDLE, 0x6B2F2A, 0xF3E3B4);
    public static final DeferredItem<Item> ARCHER_EGG = egg("candle_archer", CandleEntities.ARCHER, 0x33422F, 0xF3E3B4);
    public static final DeferredItem<Item> SERGEANT_EGG = egg("candle_sergeant", CandleEntities.SERGEANT, 0x2B2C38, 0xE7A83C);

    private CandleItems() {
    }

    private static DeferredItem<Item> egg(String of, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return REGISTRY.register(of + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(GearTab.TAB.getKey()) || event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            event.accept(CANDLE_EGG);
            event.accept(ARCHER_EGG);
            event.accept(SERGEANT_EGG);
        }
    }
}
