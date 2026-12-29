package dev.doomforge.config;

import dev.doomforge.DoomForge;
import dev.doomforge.rival.core.GormTuning;
import dev.doomforge.rival.core.RivalBody;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The Anvilbreaker. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class GormConfig {
    private static final ResourceLocation GORM = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "gorm");
    private static final GormTuning G = GormTuning.defaults();

    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.DoubleValue health;
    private static ModConfigSpec.DoubleValue armor;
    private static ModConfigSpec.DoubleValue speed;
    private static ModConfigSpec.DoubleValue rush;
    private static ModConfigSpec.DoubleValue harm;
    private static ModConfigSpec.IntValue openTicks;
    private static ModConfigSpec.DoubleValue openShare;
    private static ModConfigSpec.DoubleValue behindShare;
    private static ModConfigSpec.DoubleValue criticalShare;
    private static ModConfigSpec.DoubleValue plungeShare;
    private static ModConfigSpec.DoubleValue shutShare;
    private static ModConfigSpec.DoubleValue mostPerHit;

    private GormConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("gorm");
        enabled = b.comment("Whether Gorm comes out of the embers of his hall. Without him nobody can win his seal. His egg always works.")
                .define("enabled", true);
        health = b.defineInRange("health", G.body().health(), 1, 1024);
        armor = b.defineInRange("armor", G.body().armor(), 0, 30);
        speed = b.comment("Blocks per second, before moveSpeedBonus, which quickens him too.").defineInRange("speed", G.body().speed(), 0.5, 20);
        rush = b.comment("Blocks per second while he walks at somebody, before moveSpeedBonus.").defineInRange("rushSpeed", G.body().rush(), 0.5, 20);
        harm = b.comment("Multiplies the damage of everything he does.").defineInRange("harm", (double) G.harm(), 0, 100);
        openTicks = b.comment("Ticks he stays on his knees after bringing a pillar down.").defineInRange("openTicks", G.openTicks(), 10, 1200);
        openShare = share(b, "openShare", "Part of a blow that he takes meanwhile.", G.openShare());
        behindShare = share(b, "behindShare", "Part of a blow from behind that he takes.", G.behindShare());
        criticalShare = share(b, "criticalShare", "Part of a critical that he takes.", G.criticalShare());
        plungeShare = share(b, "plungeShare", "Part of a plunge that he takes.", G.plungeShare());
        shutShare = share(b, "shutShare", "Part of anything else that he takes.", G.shutShare());
        mostPerHit = b.comment("Most health that a single blow takes from him.").defineInRange("mostPerHit", (double) G.mostPerHit(), 1, 1024);
        b.pop();
    }

    private static ModConfigSpec.DoubleValue share(ModConfigSpec.Builder b, String name, String comment, float standard) {
        return b.comment(comment).defineInRange(name, (double) standard, 0, 10);
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean enabled() {
        return !loaded() || enabled.get();
    }

    /** False only for him while he is switched off. */
    public static boolean allows(ResourceLocation type) {
        return enabled() || !type.equals(GORM);
    }

    public static GormTuning gorm() {
        return loaded() ? new GormTuning(new RivalBody(health.get(), armor.get(), speed.get(), rush.get()), harm.get().floatValue(),
                openTicks.get(), openShare.get().floatValue(), behindShare.get().floatValue(), criticalShare.get().floatValue(),
                plungeShare.get().floatValue(), shutShare.get().floatValue(), mostPerHit.get().floatValue()) : G;
    }
}
