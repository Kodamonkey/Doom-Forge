package dev.doomforge.ruin;

import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationStub;

/** A structure that the config can stop from being built any more. Those already in the world are still there. */
public interface Standing {
    /** Whether new land gets them. */
    boolean builds();

    /** Where the one of this chunk is or would be, whatever the config says. */
    Optional<GenerationStub> whereItStands(GenerationContext context);
}
