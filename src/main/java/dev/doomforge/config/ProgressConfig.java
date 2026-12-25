package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The tree, the forges, the flask and tempering. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class ProgressConfig {
    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.DoubleValue longBreathStamina;
    private static ModConfigSpec.DoubleValue essenceWell;
    private static ModConfigSpec.IntValue murkRadius;
    private static ModConfigSpec.IntValue safeRadius;
    private static ModConfigSpec.IntValue travelEnemyRadius;
    private static ModConfigSpec.IntValue flaskCharges;
    private static ModConfigSpec.IntValue flaskTicks;
    private static ModConfigSpec.DoubleValue flaskHeal;
    private static ModConfigSpec.DoubleValue temperDamage;

    private ProgressConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("progression");
        enabled = b.comment("Learn abilities in the tree of the forges. Off: everyone has them all from the start.")
                .define("enabled", true);
        longBreathStamina = b.comment("Maximum stamina added by Long Breath.")
                .defineInRange("longBreathStamina", 5.0, 0.0, 100.0);
        essenceWell = b.comment("Maximum essence added by the Essence Well.")
                .defineInRange("essenceWellEssence", 25.0, 0.0, 1000.0);
        murkRadius = b.comment("Blocks around a lit forge that the murk stays out of.")
                .defineInRange("forgeMurkRadius", 48, 0, 256);
        safeRadius = b.comment("Blocks around a lit forge in which monsters do not appear.")
                .defineInRange("forgeSafeRadius", 24, 0, 128);
        travelEnemyRadius = b.comment("You cannot travel with an enemy after you closer than this many blocks.")
                .defineInRange("travelEnemyRadius", 24, 0, 128);
        flaskCharges = b.comment("Drinks in a full ember flask, without Deep Flask.")
                .defineInRange("flaskCharges", 3, 0, 20);
        flaskTicks = b.comment("Ticks it takes to drink from the ember flask.")
                .defineInRange("flaskDrinkTicks", 24, 1, 200);
        flaskHeal = b.comment("Health a drink gives back.")
                .defineInRange("flaskHeal", 8.0, 0.0, 100.0);
        temperDamage = b.comment("Damage added by each level of tempering, as a share of the weapon's (0.08 = 8%).")
                .defineInRange("temperDamagePerLevel", 0.08, 0.0, 2.0);
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean enabled() {
        return !loaded() || enabled.get();
    }

    public static float longBreathStamina() {
        return loaded() ? longBreathStamina.get().floatValue() : 5F;
    }

    public static float essenceWell() {
        return loaded() ? essenceWell.get().floatValue() : 25F;
    }

    public static int murkRadius() {
        return loaded() ? murkRadius.get() : 48;
    }

    public static int safeRadius() {
        return loaded() ? safeRadius.get() : 24;
    }

    public static int travelEnemyRadius() {
        return loaded() ? travelEnemyRadius.get() : 24;
    }

    public static int flaskCharges() {
        return loaded() ? flaskCharges.get() : 3;
    }

    public static int flaskTicks() {
        return loaded() ? flaskTicks.get() : 24;
    }

    public static float flaskHeal() {
        return loaded() ? flaskHeal.get().floatValue() : 8F;
    }

    public static double temperDamage() {
        return loaded() ? temperDamage.get() : 0.08;
    }
}
