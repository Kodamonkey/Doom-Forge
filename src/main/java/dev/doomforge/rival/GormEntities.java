package dev.doomforge.rival;

import dev.doomforge.DoomForge;
import dev.doomforge.gear.GearItems;
import dev.doomforge.gear.GearTab;
import dev.doomforge.rival.core.GormTuning;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Anvilbreaker and his egg. */
public final class GormEntities {
    private static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Gorm>> GORM = REGISTRY.register("gorm",
            () -> EntityType.Builder.<Gorm>of(Gorm::new, MobCategory.MONSTER).sized(2, 3.4F).eyeHeight(2.7F).fireImmune()
                    .clientTrackingRange(8).updateInterval(1).build("gorm"));
    public static final DeferredItem<DeferredSpawnEggItem> EGG = GearItems.REGISTRY.register("gorm_spawn_egg",
            () -> new DeferredSpawnEggItem(GORM, 0x2D2528, 0xFF8A2E, new Item.Properties()));

    private GormEntities() {
    }

    static void register(IEventBus modBus) {
        REGISTRY.register(modBus);
        modBus.addListener(GormEntities::onAttributes);
        modBus.addListener(GormEntities::fillTab);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(GORM.get(), Rival.attributes(GormTuning.defaults().body()).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1).build());
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(GearTab.TAB.getKey())) {
            event.accept(EGG);
        }
    }
}
