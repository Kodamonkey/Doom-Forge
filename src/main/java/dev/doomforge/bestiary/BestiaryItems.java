package dev.doomforge.bestiary;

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

/** What the creatures leave, and their eggs. */
public final class BestiaryItems {
    static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(DoomForge.MOD_ID);

    public static final DeferredItem<Item> ASH = REGISTRY.registerSimpleItem("ash");
    public static final DeferredItem<Item> VESPERITE_SHARD = REGISTRY.registerSimpleItem("vesperite_shard");
    public static final DeferredItem<Item> CINDERLING_EGG = egg("cinderling", BestiaryEntities.CINDERLING, 0x1D1A24, 0xFF8A2E);
    public static final DeferredItem<Item> STALKER_EGG = egg("stalker", BestiaryEntities.STALKER, 0x33204D, 0xE6EEFF);
    public static final DeferredItem<Item> SLAG_SENTINEL_EGG =
            egg("slag_sentinel", BestiaryEntities.SLAG_SENTINEL, 0x42424F, 0xD4501C);
    public static final DeferredItem<Item> LANTERN_WRAITH_EGG =
            egg("lantern_wraith", BestiaryEntities.LANTERN_WRAITH, 0x4F4369, 0xFFC865);

    private BestiaryItems() {
    }

    private static DeferredItem<Item> egg(String of, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return REGISTRY.register(of + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        boolean own = event.getTabKey().equals(GearTab.TAB.getKey());
        if (own) {
            event.accept(VESPERITE_SHARD);
            event.accept(ASH);
        }
        if (own || event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            event.accept(CINDERLING_EGG);
            event.accept(STALKER_EGG);
            event.accept(SLAG_SENTINEL_EGG);
            event.accept(LANTERN_WRAITH_EGG);
        }
    }
}
