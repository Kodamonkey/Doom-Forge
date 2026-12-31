package dev.doomforge.config;

import dev.doomforge.saga.core.Gift;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The saga. Part of {@link ServerConfig#SPEC}: until that has loaded there is no saga. */
public final class SagaConfig {
    private static final Map<Gift, ModConfigSpec.BooleanValue> GIFTS = new EnumMap<>(Gift.class);
    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.BooleanValue camps;

    private SagaConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("saga");
        enabled = b.comment("Unfinished: the story and what it teaches. Off: nothing of it happens, and what is saved of it is kept.")
                .define("enabled", false);
        camps = b.comment("The soldiers of the candle move into bastions whose guardian has fallen. Off: they leave, and what is saved of it is kept.")
                .define("camps", true);
        b.comment("What the saga teaches. One that is off is not given to anybody, and whoever had it cannot use it.").push("gifts");
        for (Gift gift : Gift.values()) {
            GIFTS.put(gift, b.define(gift.id(), true));
        }
        b.pop();
        b.pop();
    }

    public static boolean enabled() {
        return ServerConfig.SPEC.isLoaded() && enabled.get();
    }

    public static boolean camps() {
        return enabled() && camps.get();
    }

    /** Whether this server lets anybody have it. */
    public static boolean gift(Gift gift) {
        return ServerConfig.SPEC.isLoaded() && GIFTS.get(gift).get();
    }

    /** Those that this server gives to nobody. */
    public static Set<Gift> closed() {
        Set<Gift> closed = EnumSet.noneOf(Gift.class);
        for (Gift gift : Gift.values()) {
            if (!gift(gift)) {
                closed.add(gift);
            }
        }
        return closed;
    }
}
