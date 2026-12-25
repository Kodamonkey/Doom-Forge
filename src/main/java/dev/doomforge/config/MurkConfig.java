package dev.doomforge.config;

import dev.doomforge.murk.core.BreathTuning;
import dev.doomforge.murk.core.FieldShape;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The fog and what clears it. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class MurkConfig {
    private static final float DEFAULT_DAMAGE = 2;
    private static final int DEFAULT_LANTERN_RADIUS = 24;
    private static final int DEFAULT_HEART_RADIUS = 160;
    private static final int DEFAULT_DWELLERS = 8;

    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.DoubleValue share;
    private static ModConfigSpec.IntValue safeRadius;
    private static ModConfigSpec.IntValue floor;
    private static ModConfigSpec.IntValue top;
    private static ModConfigSpec.IntValue breathSeconds;
    private static ModConfigSpec.IntValue refillSeconds;
    private static ModConfigSpec.DoubleValue damagePerSecond;
    private static ModConfigSpec.IntValue lanternRadius;
    private static ModConfigSpec.IntValue heartRadius;
    private static ModConfigSpec.IntValue dwellersPerPlayer;

    private MurkConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        FieldShape shape = FieldShape.defaults();
        BreathTuning breath = BreathTuning.defaults();
        b.push("murk");
        enabled = b.comment("Whether there is any fog. There is none on Peaceful either.").define("enabled", true);
        share = b.comment("Part of the Overworld under the fog. Changing it moves every blotch.")
                .defineInRange("share", shape.share(), 0.0, 0.9);
        safeRadius = b.comment("Blocks around the world's spawn without fog.")
                .defineInRange("safeRadius", shape.safeRadius(), 0, 100000);
        floor = b.comment("Height under which there is no fog.").defineInRange("floor", shape.floor(), -64, 300);
        top = b.comment("Height its ceiling waves around.").defineInRange("top", shape.top(), -40, 319);
        breathSeconds = b.comment("Seconds a full breath lasts inside.")
                .defineInRange("breathSeconds", breath.maxTicks() / 20, 5, 7200);
        refillSeconds = b.comment("Seconds outside to get it all back.")
                .defineInRange("refillSeconds", breath.refillTicks() / 20, 1, 3600);
        damagePerSecond = b.comment("Damage every second once it has run out.")
                .defineInRange("damagePerSecond", DEFAULT_DAMAGE, 0.0, 100.0);
        lanternRadius = b.comment("Blocks a ward lantern keeps clear. Lanterns already placed keep theirs.")
                .defineInRange("lanternRadius", DEFAULT_LANTERN_RADIUS, 4, 128);
        heartRadius = b.comment("Blocks a broken heart clears for ever.")
                .defineInRange("heartRadius", DEFAULT_HEART_RADIUS, 16, 1024);
        dwellersPerPlayer = b.comment("Most mobs of the fog near each player inside it. 0: none.")
                .defineInRange("dwellersPerPlayer", DEFAULT_DWELLERS, 0, 64);
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean enabled() {
        return !loaded() || enabled.get();
    }

    public static FieldShape shape() {
        return loaded() ? new FieldShape(share.get(), safeRadius.get(), floor.get(), top.get()) : FieldShape.defaults();
    }

    public static BreathTuning breath() {
        BreathTuning d = BreathTuning.defaults();
        return loaded() ? new BreathTuning(breathSeconds.get() * 20, refillSeconds.get() * 20, d.hurtEvery()) : d;
    }

    public static float damagePerSecond() {
        return loaded() ? damagePerSecond.get().floatValue() : DEFAULT_DAMAGE;
    }

    public static int lanternRadius() {
        return loaded() ? lanternRadius.get() : DEFAULT_LANTERN_RADIUS;
    }

    public static int heartRadius() {
        return loaded() ? heartRadius.get() : DEFAULT_HEART_RADIUS;
    }

    public static int dwellersPerPlayer() {
        return loaded() ? dwellersPerPlayer.get() : DEFAULT_DWELLERS;
    }
}
