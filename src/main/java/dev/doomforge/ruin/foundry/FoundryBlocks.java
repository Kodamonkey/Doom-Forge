package dev.doomforge.ruin.foundry;

import dev.doomforge.DoomForge;
import dev.doomforge.gear.GearTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The iron of the foundry and its machines. */
public final class FoundryBlocks {
    private static final float UNBREAKABLE = 3600000.0F;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DoomForge.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DoomForge.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DoomForge.MOD_ID);

    public static final DeferredBlock<PlateBlock> PLATE = BLOCKS.registerBlock("foundry_plate", PlateBlock::new,
            iron().strength(5.0F, 12.0F));
    public static final DeferredBlock<TransparentBlock> GRATE = BLOCKS.registerBlock("foundry_grate", TransparentBlock::new,
            iron().strength(4.0F, 12.0F).noOcclusion().isValidSpawn((s, l, p, e) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredBlock<LampBlock> LAMP = BLOCKS.registerBlock("foundry_lamp", LampBlock::new,
            iron().strength(3.0F, 6.0F).lightLevel(s -> s.getValue(LampBlock.LIT) ? 14 : 0));
    /** Cannot be broken in survival: without both, the great door would never open. */
    public static final DeferredBlock<CrucibleBlock> CRUCIBLE = BLOCKS.registerBlock("crucible", CrucibleBlock::new,
            iron().strength(-1.0F, UNBREAKABLE).noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK)
                    .lightLevel(s -> s.getValue(CrucibleBlock.LIT) ? 15 : 7));
    public static final DeferredBlock<FireJetBlock> FIRE_JET = BLOCKS.registerBlock("fire_jet", FireJetBlock::new,
            iron().strength(5.0F, 12.0F).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<FoundryDoorBlock> DOOR = BLOCKS.registerBlock("foundry_door", FoundryDoorBlock::new, door());
    /** The middle of its top row: it knows the crucibles and draws the whole door. */
    public static final DeferredBlock<FoundryDoorHeartBlock> DOOR_HEART =
            BLOCKS.registerBlock("foundry_door_heart", FoundryDoorHeartBlock::new, door());

    public static final DeferredItem<BlockItem> PLATE_ITEM = ITEMS.registerSimpleBlockItem(PLATE);
    public static final DeferredItem<BlockItem> GRATE_ITEM = ITEMS.registerSimpleBlockItem(GRATE);
    public static final DeferredItem<BlockItem> LAMP_ITEM = ITEMS.registerSimpleBlockItem(LAMP);
    public static final DeferredItem<BlockItem> FIRE_JET_ITEM = ITEMS.registerSimpleBlockItem(FIRE_JET);
    public static final DeferredItem<BlockItem> CRUCIBLE_ITEM = ITEMS.registerSimpleBlockItem(CRUCIBLE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrucibleEntity>> CRUCIBLE_ENTITY =
            BLOCK_ENTITIES.register("crucible",
                    () -> BlockEntityType.Builder.of(CrucibleEntity::new, CRUCIBLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FireJetEntity>> FIRE_JET_ENTITY =
            BLOCK_ENTITIES.register("fire_jet",
                    () -> BlockEntityType.Builder.of(FireJetEntity::new, FIRE_JET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FoundryDoorEntity>> DOOR_ENTITY =
            BLOCK_ENTITIES.register("foundry_door",
                    () -> BlockEntityType.Builder.of(FoundryDoorEntity::new, DOOR_HEART.get()).build(null));

    private FoundryBlocks() {
    }

    private static BlockBehaviour.Properties iron() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.NETHERITE_BLOCK)
                .requiresCorrectToolForDrops();
    }

    /** Solid also when open: water must not wash away the block that remembers the hall. */
    private static BlockBehaviour.Properties door() {
        return iron().strength(-1.0F, UNBREAKABLE).noLootTable().noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK)
                .isValidSpawn((s, l, p, e) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(FoundryBlocks::onCreativeTab);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (GearTab.TAB.getKey().equals(event.getTabKey())) {
            event.accept(PLATE_ITEM);
            event.accept(GRATE_ITEM);
            event.accept(LAMP_ITEM);
            event.accept(FIRE_JET_ITEM);
            event.accept(CRUCIBLE_ITEM);
        }
    }
}
