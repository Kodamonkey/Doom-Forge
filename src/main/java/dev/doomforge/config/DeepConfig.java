package dev.doomforge.config;

import dev.doomforge.deep.core.EchoRule;
import dev.doomforge.deep.core.VhalTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The Deep Forge and the last smith. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class DeepConfig {
    private static final double DEFAULT_FALL_DAMAGE = 6;

    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.DoubleValue health;
    private static ModConfigSpec.DoubleValue armor;
    private static ModConfigSpec.DoubleValue harm;
    private static ModConfigSpec.DoubleValue posture;
    private static ModConfigSpec.DoubleValue openShare;
    private static ModConfigSpec.DoubleValue shutShare;
    private static ModConfigSpec.DoubleValue mostPerHit;
    private static ModConfigSpec.DoubleValue echoHealth;
    private static ModConfigSpec.DoubleValue echoHarm;
    private static ModConfigSpec.IntValue mostEchoes;
    private static ModConfigSpec.DoubleValue fallDamage;

    private DeepConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        VhalTuning vhal = VhalTuning.defaults();
        EchoRule echo = EchoRule.defaults();
        b.push("deep");
        enabled = b.comment("Whether the gate of the Deep Forge opens to those who hold the three seals.").define("enabled", true);
        fallDamage = b.comment("Damage to whoever falls from the hall, before being thrown back into it.")
                .defineInRange("fallDamage", DEFAULT_FALL_DAMAGE, 0.0, 1000.0);
        b.push("vhal");
        health = b.comment("Health of the last smith.").defineInRange("health", vhal.health(), 1.0, 1024.0);
        armor = b.defineInRange("armor", vhal.armor(), 0.0, 30.0);
        harm = b.comment("Multiplies the damage of everything he does.").defineInRange("harm", vhal.harm(), 0.0, 100.0);
        posture = b.comment("Posture that parries wear down. At 0 he is helpless for a while.")
                .defineInRange("posture", vhal.posture(), 1.0, 100000.0);
        openShare = b.comment("Part of a blow that he takes while he rests after an attack, or is helpless.")
                .defineInRange("openShare", vhal.openShare(), 0.0, 10.0);
        shutShare = b.comment("Part of a blow that he takes the rest of the time.")
                .defineInRange("shutShare", vhal.shutShare(), 0.0, 10.0);
        mostPerHit = b.comment("Most health that a single blow takes from him.")
                .defineInRange("mostPerHit", vhal.mostPerHit(), 1.0, 1024.0);
        echoHealth = b.comment("After each victory he comes back with this much more health, as a part of his own.")
                .defineInRange("echoHealth", echo.healthEach(), 0.0, 100.0);
        echoHarm = b.comment("The same for his damage.").defineInRange("echoHarm", echo.harmEach(), 0.0, 100.0);
        mostEchoes = b.comment("Victories after which he grows no stronger.").defineInRange("mostEchoes", echo.most(), 0, 100);
        b.pop();
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean enabled() {
        return !loaded() || enabled.get();
    }

    public static float fallDamage() {
        return loaded() ? fallDamage.get().floatValue() : (float) DEFAULT_FALL_DAMAGE;
    }

    public static VhalTuning vhal() {
        VhalTuning d = VhalTuning.defaults();
        return loaded() ? new VhalTuning(health.get(), armor.get(), harm.get().floatValue(), posture.get().floatValue(),
                d.wakeWithin(), openShare.get().floatValue(), shutShare.get().floatValue(), mostPerHit.get().floatValue()) : d;
    }

    public static EchoRule echo() {
        return loaded() ? new EchoRule(echoHealth.get(), echoHarm.get(), mostEchoes.get()) : EchoRule.defaults();
    }
}
