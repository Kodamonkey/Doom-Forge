package dev.doomforge.grave;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/**
 * How other parts of the mod change a tombstone when it is made. Register once, while the mod loads. The first
 * rule with an answer wins. To move one that already stands, {@link Graves#move}.
 */
public final class GraveRules {
    private static final List<GraveRule> RULES = new CopyOnWriteArrayList<>();

    private GraveRules() {
    }

    public static void register(GraveRule rule) {
        RULES.add(rule);
    }

    static GraveSpot place(ServerPlayer dead, DamageSource cause, GraveSpot proposed) {
        GraveSpot other = first(r -> r.place(dead, cause, proposed));
        return other == null ? proposed : other;
    }

    @Nullable
    static Component waiting(ServerPlayer dead, DamageSource cause) {
        return first(r -> r.waiting(dead, cause));
    }

    @Nullable
    private static <T> T first(Function<GraveRule, T> question) {
        for (GraveRule rule : RULES) {
            T answer = question.apply(rule);
            if (answer != null) {
                return answer;
            }
        }
        return null;
    }
}
