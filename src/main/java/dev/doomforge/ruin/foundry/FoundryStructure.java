package dev.doomforge.ruin.foundry;

import com.mojang.serialization.MapCodec;
import dev.doomforge.config.FoundryConfig;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** {@code doomforge:sunken_foundry}. */
public final class FoundryStructure extends Structure {
    public static final MapCodec<FoundryStructure> CODEC = simpleCodec(FoundryStructure::new);

    public FoundryStructure(StructureSettings settings) {
        super(settings);
    }

    /** Also what {@code /locate} and the guide ask: whether there is one here has to be known without building it. */
    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!FoundryConfig.enabled()) {
            return Optional.empty();
        }
        return FoundrySite.find(context).map(site -> new GenerationStub(site.gate(),
                builder -> FoundryPiece.of(site.rooms(), site.origin()).forEach(builder::addPiece)));
    }

    @Override
    public StructureType<?> type() {
        return FoundryWorldgen.STRUCTURE.get();
    }
}
