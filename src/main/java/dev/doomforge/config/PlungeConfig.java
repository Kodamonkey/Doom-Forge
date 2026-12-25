package dev.doomforge.config;

import dev.doomforge.combat.core.PlungeTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The plunge and the ground wave of the weapons that have one; inside the combat section. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class PlungeConfig {
    private static ModConfigSpec.DoubleValue pitch;
    private static ModConfigSpec.DoubleValue clearance;
    private static ModConfigSpec.DoubleValue speed;
    private static ModConfigSpec.DoubleValue baseDamage;
    private static ModConfigSpec.DoubleValue damagePerBlock;
    private static ModConfigSpec.DoubleValue maxDamage;
    private static ModConfigSpec.DoubleValue radius;
    private static ModConfigSpec.DoubleValue knockback;
    private static ModConfigSpec.IntValue staggerTicks;
    private static ModConfigSpec.IntValue recoveryTicks;
    private static ModConfigSpec.DoubleValue waveReach;
    private static ModConfigSpec.DoubleValue waveDamage;

    private PlungeConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        PlungeTuning d = PlungeTuning.defaults();
        pitch = b.comment("How far down the player has to look for an attack in the air to be a plunge, in degrees.")
                .defineInRange("plungePitch", (double) d.pitch(), 0.0, 90.0);
        clearance = b.comment("Blocks of air that must be under the feet for a plunge.")
                .defineInRange("plungeClearance", d.clearance(), 0.0, 20.0);
        speed = b.comment("Blocks per tick a player falls in a plunge.")
                .defineInRange("plungeSpeed", d.speed(), 0.5, 3.0);
        baseDamage = b.comment("Damage of a plunge, as a share of the weapon's damage.")
                .defineInRange("plungeDamage", tidy(d.baseDamage()), 0.0, 10.0);
        damagePerBlock = b.comment("What each block fallen adds to that share.")
                .defineInRange("plungeDamagePerBlock", tidy(d.damagePerBlock()), 0.0, 1.0);
        maxDamage = b.comment("The most that share gets to.")
                .defineInRange("plungeMaxDamage", tidy(d.maxDamage()), 0.0, 20.0);
        radius = b.comment("Blocks around the feet that a plunge reaches.")
                .defineInRange("plungeRadius", d.radius(), 0.5, 10.0);
        knockback = b.comment("Knockback of a plunge, away from where it lands and before enchantments.")
                .defineInRange("plungeKnockback", tidy(d.knockback()), 0.0, 5.0);
        staggerTicks = b.comment("Ticks that a plunge staggers an ordinary mob.")
                .defineInRange("plungeStaggerTicks", d.staggerTicks(), 0, 200);
        recoveryTicks = b.comment("Ticks after a plunge in which the player can neither move nor strike.")
                .defineInRange("plungeRecoveryTicks", d.recoveryTicks(), 0, 60);
        waveReach = b.comment("Blocks that the ground wave of the Anvilbreaker runs, from a critical or a plunge.")
                .defineInRange("weaponWaveReach", d.waveReach(), 0.0, 16.0);
        waveDamage = b.comment("Damage of that wave, as a share of the weapon's damage.")
                .defineInRange("weaponWaveDamage", tidy(d.waveDamage()), 0.0, 10.0);
    }

    public static PlungeTuning tuning() {
        if (!ServerConfig.SPEC.isLoaded()) {
            return PlungeTuning.defaults();
        }
        return new PlungeTuning(pitch.get().floatValue(), clearance.get(), speed.get(), baseDamage.get().floatValue(),
                damagePerBlock.get().floatValue(), maxDamage.get().floatValue(), radius.get(),
                knockback.get().floatValue(), staggerTicks.get(), recoveryTicks.get(), waveReach.get(),
                waveDamage.get().floatValue());
    }

    /** 0.08f as the double 0.08, so the file stays readable. */
    private static double tidy(float value) {
        return Double.parseDouble(Float.toString(value));
    }
}
