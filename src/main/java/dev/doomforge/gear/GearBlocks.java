package dev.doomforge.gear;

import dev.doomforge.DoomForge;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Vesperite in the ground and in storage. Hardness as Minecraft's own ores and metal blocks. */
public final class GearBlocks {
    public static final DeferredRegister.Blocks REGISTRY = DeferredRegister.createBlocks(DoomForge.MOD_ID);

    public static final DeferredBlock<Block> VESPERITE_ORE = REGISTRY.registerSimpleBlock("vesperite_ore",
            stone(MapColor.STONE, SoundType.STONE).strength(3.0F, 3.0F));
    public static final DeferredBlock<Block> DEEPSLATE_VESPERITE_ORE = REGISTRY.registerSimpleBlock(
            "deepslate_vesperite_ore", stone(MapColor.DEEPSLATE, SoundType.DEEPSLATE).strength(4.5F, 3.0F));
    public static final DeferredBlock<Block> RAW_VESPERITE_BLOCK = REGISTRY.registerSimpleBlock("raw_vesperite_block",
            stone(MapColor.COLOR_PURPLE, SoundType.STONE).strength(5.0F, 6.0F));
    public static final DeferredBlock<Block> VESPERITE_BLOCK = REGISTRY.registerSimpleBlock("vesperite_block",
            stone(MapColor.COLOR_PURPLE, SoundType.METAL).strength(5.0F, 6.0F));

    private GearBlocks() {
    }

    private static BlockBehaviour.Properties stone(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound)
                .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops();
    }
}
