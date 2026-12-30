package dev.doomforge.config;

import dev.doomforge.foe.core.FoeKind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.Difficulty;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Warned blows, group turns and staggers. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class FoeConfig {
    private static final int EASY_TURNS = 1;
    private static final int NORMAL_TURNS = 2;
    private static final int HARD_TURNS = 2;
    private static final int IMPACT_GAP = 15;
    private static final double DAMAGE = 1.5;
    private static final double DAMAGE_CAP = 8;
    private static final double APPROACH = 1.4;

    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.IntValue easyTurns;
    private static ModConfigSpec.IntValue normalTurns;
    private static ModConfigSpec.IntValue hardTurns;
    private static ModConfigSpec.IntValue impactGap;
    private static ModConfigSpec.DoubleValue damage;
    private static ModConfigSpec.DoubleValue damageCap;
    private static ModConfigSpec.DoubleValue approach;
    private static ModConfigSpec.BooleanValue highSweeps;
    private static final Map<FoeKind, ModConfigSpec.IntValue> WINDUP = new EnumMap<>(FoeKind.class);
    private static final Map<FoeKind, ModConfigSpec.IntValue> RECOVERY = new EnumMap<>(FoeKind.class);

    private FoeConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("enemies");
        enabled = b.comment("Monsters warn before each blow against a player, take turns and rest after it.",
                "Off, or with the combat off: they fight as in Minecraft.")
                .define("enemiesEnabled", true);
        easyTurns = b.comment("How many monsters may attack the same player at once in Easy.")
                .defineInRange("turnsEasy", EASY_TURNS, 1, 20);
        normalTurns = b.comment("The same in Normal.")
                .defineInRange("turnsNormal", NORMAL_TURNS, 1, 20);
        hardTurns = b.comment("The same in Hard.")
                .defineInRange("turnsHard", HARD_TURNS, 1, 20);
        impactGap = b.comment("Minimum ticks between the blows of two different monsters against the same player.")
                .defineInRange("impactGap", IMPACT_GAP, 0, 100);
        damage = b.comment("Damage of the weak monsters, those that hit for 6 or less in Normal, against a player.")
                .defineInRange("weakDamage", DAMAGE, 1.0, 10.0);
        damageCap = b.comment("The factor above never takes a blow past this damage in Normal.")
                .defineInRange("weakDamageCap", DAMAGE_CAP, 1.0, 100.0);
        approach = b.comment("Speed of the slow monsters while they go for a player.")
                .defineInRange("slowSpeed", APPROACH, 1.0, 5.0);
        highSweeps = b.comment("Some blows of the Rune Knight, Oren, zombies, vindicators and wither skeletons pass over whoever",
                "rolls or slides. Only with combat.newCore.")
                .define("highSweeps", true);
        b.push("times");
        for (FoeKind kind : FoeKind.values()) {
            WINDUP.put(kind, b.comment("Ticks of warning before the blow lands.")
                    .defineInRange(kind.configName() + "Windup", kind.windup(), 4, 100));
            RECOVERY.put(kind, b.comment("Ticks of rest after the blow.")
                    .defineInRange(kind.configName() + "Recovery", kind.recovery(), 0, 200));
        }
        b.pop();
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    /** Monsters warn, take turns and rest. Needs the combat to be on too. */
    public static boolean active() {
        return !loaded() || enabled.get() && ServerConfig.combatEnabled();
    }

    /** Some of their blows pass over whoever rolls or slides. Needs the new core. */
    public static boolean highSweeps() {
        return ServerConfig.newCore() && highSweeps.get();
    }

    public static int turns(Difficulty difficulty) {
        return switch (difficulty) {
            case PEACEFUL, EASY -> loaded() ? easyTurns.get() : EASY_TURNS;
            case NORMAL -> loaded() ? normalTurns.get() : NORMAL_TURNS;
            case HARD -> loaded() ? hardTurns.get() : HARD_TURNS;
        };
    }

    public static int impactGap() {
        return loaded() ? impactGap.get() : IMPACT_GAP;
    }

    public static double damageFactor() {
        return loaded() ? damage.get() : DAMAGE;
    }

    public static double damageCap() {
        return loaded() ? damageCap.get() : DAMAGE_CAP;
    }

    public static double approachFactor() {
        return loaded() ? approach.get() : APPROACH;
    }

    public static int windup(FoeKind kind) {
        return loaded() ? WINDUP.get(kind).get() : kind.windup();
    }

    public static int recovery(FoeKind kind) {
        return loaded() ? RECOVERY.get(kind).get() : kind.recovery();
    }
}
