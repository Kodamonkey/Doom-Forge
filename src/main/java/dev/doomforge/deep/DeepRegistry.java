package dev.doomforge.deep;

import dev.doomforge.DoomForge;
import dev.doomforge.gear.GearTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything this part puts in the game's registries. The blocks of the hall have no item: nobody carries them away. */
public final class DeepRegistry {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DoomForge.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DoomForge.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);

    public static final DeferredBlock<HallBlock> PLATE = hall("hall_plate", 0);
    public static final DeferredBlock<HallBlock> TILE = hall("hall_tile", 0);
    public static final DeferredBlock<HallBlock> IRON = hall("hall_iron", 0);
    public static final DeferredBlock<HallBlock> TRIM = hall("hall_trim", 0);
    public static final DeferredBlock<HallBlock> BRICK = hall("hall_brick", 0);
    public static final DeferredBlock<HallBlock> RIB = hall("hall_rib", 0);
    public static final DeferredBlock<HallBlock> ANVIL = hall("hall_anvil", 7);
    /** The way out of a place: the map has to show it. */
    public static final DeferredBlock<HallBlock> EMBERS =
            BLOCKS.registerBlock("hall_embers", HallBlock::new, iron().mapColor(MapColor.COLOR_ORANGE).lightLevel(s -> 13));
    /** The metal under the floor: cold, running, about to burst or burning. */
    public static final DeferredBlock<HallBlock> CHANNEL =
            BLOCKS.registerBlock("hall_channel", HallBlock::new, iron().lightLevel(s -> HallBlock.light(s, 6, 9, 12, 15)));
    /** The fire behind the great mouth. */
    public static final DeferredBlock<HallFireBlock> FIRE =
            BLOCKS.registerBlock("hall_fire", HallFireBlock::new, iron().lightLevel(s -> HallBlock.light(s, 13, 14, 15, 15)));

    public static final DeferredHolder<EntityType<?>, EntityType<Vhal>> VHAL = ENTITIES.register("vhal",
            () -> EntityType.Builder.<Vhal>of(Vhal::new, MobCategory.MONSTER).sized(1.6F, 3.1F).eyeHeight(2.6F).fireImmune()
                    .noSave().clientTrackingRange(8).updateInterval(1).build("vhal"));
    /** What repeats his last cut. */
    public static final DeferredHolder<EntityType<?>, EntityType<VhalShadow>> VHAL_SHADOW = ENTITIES.register("vhal_shadow",
            () -> EntityType.Builder.<VhalShadow>of(VhalShadow::new, MobCategory.MISC).sized(1.6F, 3.1F).eyeHeight(2.6F).fireImmune()
                    .noSave().noSummon().clientTrackingRange(8).updateInterval(1).build("vhal_shadow"));
    public static final DeferredHolder<EntityType<?>, EntityType<FloorMark>> FLOOR_MARK = ENTITIES.register("floor_mark",
            () -> EntityType.Builder.<FloorMark>of(FloorMark::new, MobCategory.MISC).sized(0.5F, 0.1F).fireImmune()
                    .noSave().noSummon().clientTrackingRange(8).updateInterval(1).build("floor_mark"));

    public static final DeferredItem<DeferredSpawnEggItem> VHAL_EGG = ITEMS.registerItem("vhal_spawn_egg",
            p -> new DeferredSpawnEggItem(VHAL, 0x26252D, 0xFF8A2E, p));

    private DeepRegistry() {
    }

    private static BlockBehaviour.Properties iron() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.NETHERITE_BLOCK)
                .strength(-1.0F, 3600000.0F).noLootTable().pushReaction(PushReaction.BLOCK)
                .isValidSpawn((state, level, pos, type) -> false);
    }

    private static DeferredBlock<HallBlock> hall(String name, int light) {
        return BLOCKS.registerBlock(name, HallBlock::new, iron().lightLevel(s -> light));
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        DeepAttachments.REGISTRY.register(modBus);
        modBus.addListener(DeepRegistry::addAttributes);
        modBus.addListener(DeepRegistry::fillTab);
    }

    private static void addAttributes(EntityAttributeCreationEvent event) {
        event.put(VHAL.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.ARMOR, 10)
                .add(Attributes.MOVEMENT_SPEED, Vhal.SPEED).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 0.6).build());
        event.put(VHAL_SHADOW.get(), Monster.createMonsterAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(GearTab.TAB.getKey())) {
            event.accept(VHAL_EGG);
        }
    }
}
