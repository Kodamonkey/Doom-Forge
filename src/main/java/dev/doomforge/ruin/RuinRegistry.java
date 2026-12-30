package dev.doomforge.ruin;

import dev.doomforge.DoomForge;
import dev.doomforge.gear.GearTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the ruins add to the game: their stone, their ash and the way they are built. */
public final class RuinRegistry {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DoomForge.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DoomForge.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DoomForge.MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, DoomForge.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, DoomForge.MOD_ID);
    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, DoomForge.MOD_ID);

    /**
     * No item on purpose: an ember trap without a plan does nothing. Solid although one walks through it: otherwise
     * water would wash it away, and what sleeps in it.
     */
    public static final DeferredBlock<EmberTrapBlock> EMBER_TRAP = BLOCKS.registerBlock("ember_trap", EmberTrapBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.0F, 3600000.0F).noOcclusion()
                    .forceSolidOn().noLootTable().sound(SoundType.GRAVEL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(s -> s.getValue(EmberTrapBlock.LOOK).light()).isValidSpawn((s, l, p, t) -> false));
    public static final DeferredBlock<SteleBlock> STELE = BLOCKS.registerBlock("stele", SteleBlock::new,
            stone().strength(25.0F, 1200.0F).noOcclusion().noLootTable().lightLevel(s -> 5).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<StoneKnightBlock> STONE_KNIGHT = BLOCKS.registerBlock("stone_knight",
            StoneKnightBlock::new, stone().strength(3.0F, 6.0F).noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<Block> DARK_IRON = BLOCKS.registerSimpleBlock("dark_iron",
            stone().strength(4.0F, 8.0F).sound(SoundType.NETHERITE_BLOCK));
    /** Letters of ember in the wall. */
    public static final DeferredBlock<Block> EMBER_RUNES = BLOCKS.registerSimpleBlock("ember_runes",
            stone().strength(3.5F, 6.0F).lightLevel(s -> 10));
    /** Letters of sorcery. */
    public static final DeferredBlock<Block> VEILED_RUNES = BLOCKS.registerSimpleBlock("veiled_runes",
            stone().strength(3.5F, 6.0F).lightLevel(s -> 13));
    public static final DeferredBlock<BrazierBlock> BRAZIER = BLOCKS.registerBlock("brazier", BrazierBlock::new,
            stone().strength(3.0F, 6.0F).sound(SoundType.LANTERN).noOcclusion().lightLevel(s -> s.getValue(Fires.LIT) ? 14 : 0));
    public static final DeferredBlock<AshBlock> ASH_BLOCK = BLOCKS.registerBlock("ash_block", AshBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_GRAY).strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<RotatedPillarBlock> ASH_ROOT = BLOCKS.registerBlock("ash_root",
            RotatedPillarBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE)
                    .strength(1.5F, 3.0F).sound(SoundType.STEM));
    public static final DeferredBlock<AshVeilBlock> ASH_VEIL = BLOCKS.registerBlock("ash_veil", AshVeilBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.3F).sound(SoundType.WOOL)
                    .noCollission().noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmberTrapEntity>> TRAP_ENTITY =
            BLOCK_ENTITIES.register("ember_trap",
                    () -> BlockEntityType.Builder.of(EmberTrapEntity::new, EMBER_TRAP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SteleEntity>> STELE_ENTITY =
            BLOCK_ENTITIES.register("stele",
                    () -> BlockEntityType.Builder.of(SteleEntity::new, STELE.get()).build(null));

    public static final DeferredHolder<StructureType<?>, StructureType<RuinStructure>> RUIN =
            STRUCTURES.register("ruin", () -> () -> RuinStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> RUIN_PIECE =
            PIECES.register("ruin", () -> (StructurePieceType.ContextlessType) RuinPiece::new);
    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<ClearOfRuins>> CLEAR_OF_RUINS =
            PLACEMENTS.register("clear_of_ruins", () -> () -> ClearOfRuins.CODEC);

    private static final DeferredItem<?>[] SHOWN = {
        ITEMS.registerSimpleBlockItem(DARK_IRON), ITEMS.registerSimpleBlockItem(EMBER_RUNES),
        ITEMS.registerSimpleBlockItem(VEILED_RUNES), ITEMS.registerSimpleBlockItem(STONE_KNIGHT),
        ITEMS.registerSimpleBlockItem(STELE), ITEMS.registerSimpleBlockItem(BRAZIER),
        ITEMS.registerSimpleBlockItem(ASH_BLOCK),
        ITEMS.registerSimpleBlockItem(ASH_ROOT), ITEMS.registerSimpleBlockItem(ASH_VEIL)
    };

    private RuinRegistry() {
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).sound(SoundType.DEEPSLATE_BRICKS)
                .requiresCorrectToolForDrops();
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
        PLACEMENTS.register(modBus);
        modBus.addListener(RuinRegistry::onCreativeTab);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (GearTab.TAB.getKey().equals(event.getTabKey())) {
            for (DeferredItem<?> item : SHOWN) {
                event.accept(item);
            }
        }
    }
}
