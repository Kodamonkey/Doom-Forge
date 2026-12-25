package dev.doomforge.path;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

/** {@code doomforge:deed}: a player has done something of this mod, by name. */
public final class DeedTrigger extends SimpleCriterionTrigger<DeedTrigger.Condition> {
    /** @param deed a {@link dev.doomforge.path.core.Deed#id} */
    public record Condition(Optional<ContextAwarePredicate> player, String deed) implements SimpleInstance {
        private static final Codec<Condition> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Condition::player),
                Codec.STRING.fieldOf("deed").forGetter(Condition::deed)
        ).apply(i, Condition::new));
    }

    @Override
    public Codec<Condition> codec() {
        return Condition.CODEC;
    }

    void trigger(ServerPlayer player, String deed) {
        trigger(player, condition -> condition.deed.equals(deed));
    }
}
