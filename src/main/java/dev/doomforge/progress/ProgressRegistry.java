package dev.doomforge.progress;

import com.mojang.serialization.Codec;
import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything this part puts in the game's registries. */
public final class ProgressRegistry {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DoomForge.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DoomForge.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DoomForge.MOD_ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, DoomForge.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, DoomForge.MOD_ID);

    /** Cannot be broken in survival: a ruin never loses its forge by accident. */
    public static final DeferredBlock<ForgeBlock> FORGE = BLOCKS.registerBlock("forge", ForgeBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.LODESTONE)
                    .strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(ForgeBlock.LIT) ? 15 : 0));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgeBlockEntity>> FORGE_ENTITY =
            BLOCK_ENTITIES.register("forge",
                    () -> BlockEntityType.Builder.of(ForgeBlockEntity::new, FORGE.get()).build(null));

    public static final DeferredItem<BlockItem> FORGE_ITEM = ITEMS.registerSimpleBlockItem(FORGE);
    public static final DeferredItem<EmberFlaskItem> EMBER_FLASK = ITEMS.registerItem("ember_flask",
            p -> new EmberFlaskItem(p.stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()));
    public static final DeferredItem<GuideEmberItem> GUIDE_EMBER = ITEMS.registerItem("guide_ember",
            p -> new GuideEmberItem(p.stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()));

    /** How many times a weapon has been tempered. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TEMPER =
            COMPONENTS.registerComponentType("temper",
                    b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** A spark that floats up and dies. */
    public static final Supplier<SimpleParticleType> EMBER = PARTICLES.register("ember", () -> new SimpleParticleType(false));
    /** The column over a cold forge. */
    public static final Supplier<SimpleParticleType> FORGE_SMOKE =
            PARTICLES.register("forge_smoke", () -> new SimpleParticleType(true));

    private ProgressRegistry() {
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        PARTICLES.register(modBus);
        COMPONENTS.register(modBus);
        ProgressAttachments.REGISTRY.register(modBus);
    }
}
