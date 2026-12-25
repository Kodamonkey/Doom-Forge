package dev.doomforge.ruin.foundry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.config.FoundryConfig;
import dev.doomforge.ruin.Standing;
import dev.doomforge.ruin.Yield;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** {@code doomforge:sunken_foundry}. */
public final class FoundryStructure extends Structure implements Standing {
    public static final MapCodec<FoundryStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Yield.CODEC.listOf().optionalFieldOf("yields_to", List.of()).forGetter(s -> s.yields)
    ).apply(i, FoundryStructure::new));

    private final List<Yield> yields;

    public FoundryStructure(StructureSettings settings, List<Yield> yields) {
        super(settings);
        this.yields = yields;
    }

    /** Also what {@code /locate} and the guide ask: whether there is one here has to be known without building it. */
    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return FoundrySite.find(context).filter(site -> !Yield.toAny(yields, context)).map(site -> new GenerationStub(site.gate(),
                builder -> FoundryPiece.of(site.rooms(), site.origin()).forEach(builder::addPiece)));
    }

    @Override
    public Optional<GenerationStub> findValidGenerationPoint(GenerationContext context) {
        return builds() ? whereItStands(context) : Optional.empty();
    }

    @Override
    public boolean builds() {
        return FoundryConfig.enabled();
    }

    @Override
    public Optional<GenerationStub> whereItStands(GenerationContext context) {
        return super.findValidGenerationPoint(context);
    }

    @Override
    public StructureType<?> type() {
        return FoundryWorldgen.STRUCTURE.get();
    }
}
