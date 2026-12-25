package dev.doomforge.murk;

import dev.doomforge.DoomForge;
import dev.doomforge.gear.GearTab;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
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

/** What the fog adds to the game: two blocks and the specks that float in it. */
public final class MurkBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DoomForge.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DoomForge.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DoomForge.MOD_ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, DoomForge.MOD_ID);

    public static final DeferredBlock<WardLanternBlock> WARD_LANTERN = BLOCKS.registerBlock("ward_lantern",
            WardLanternBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn()
                    .strength(3.5F).sound(SoundType.LANTERN).lightLevel(s -> 15).noOcclusion()
                    .requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY));
    /** Sealed, nothing breaks it: see {@link MurkHeartBlock}. */
    public static final DeferredBlock<MurkHeartBlock> MURK_HEART = BLOCKS.registerBlock("murk_heart",
            MurkHeartBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(4.0F, 3600000.0F).sound(SoundType.SCULK_CATALYST).noOcclusion()
                    .lightLevel(s -> s.getValue(MurkHeartBlock.LOOK).light()).pushReaction(PushReaction.BLOCK));

    public static final DeferredItem<BlockItem> WARD_LANTERN_ITEM = ITEMS.registerSimpleBlockItem(WARD_LANTERN);
    public static final DeferredItem<BlockItem> MURK_HEART_ITEM =
            ITEMS.registerSimpleBlockItem(MURK_HEART, new Item.Properties().rarity(Rarity.RARE));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MurkHeartEntity>> HEART_ENTITY =
            BLOCK_ENTITIES.register("murk_heart",
                    () -> BlockEntityType.Builder.of(MurkHeartEntity::new, MURK_HEART.get()).build(null));

    /** A flake of ash adrift in the fog. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ASH =
            PARTICLES.register("murk_ash", () -> new SimpleParticleType(false));
    /** The same after the ending: a speck of light. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GOLD =
            PARTICLES.register("murk_gold", () -> new SimpleParticleType(false));
    /** What rises from the ground where something is about to come out, and what a lantern drives away. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WISP =
            PARTICLES.register("murk_wisp", () -> new SimpleParticleType(true));

    private MurkBlocks() {
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        PARTICLES.register(modBus);
        modBus.addListener(MurkBlocks::onCreativeTab);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (GearTab.TAB.getKey().equals(event.getTabKey())) {
            event.accept(WARD_LANTERN_ITEM);
            event.accept(MURK_HEART_ITEM);
        }
    }
}
