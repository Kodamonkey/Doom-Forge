package dev.doomforge.ruin.foundry;

import dev.doomforge.DoomForge;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What Minecraft needs to know to generate foundries. The rest is data: {@code worldgen/structure} and {@code structure_set}. */
final class FoundryWorldgen {
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, DoomForge.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, DoomForge.MOD_ID);

    static final DeferredHolder<StructureType<?>, StructureType<FoundryStructure>> STRUCTURE =
            STRUCTURES.register("sunken_foundry", () -> () -> FoundryStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register("foundry_room", () -> (StructurePieceType.ContextlessType) FoundryPiece::new);

    private FoundryWorldgen() {
    }

    static void register(IEventBus modBus) {
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
    }
}
