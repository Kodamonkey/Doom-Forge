package dev.doomforge.config;

import dev.doomforge.combat.core.TrophyTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** What the guardians' weapons do; inside the combat section. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class TrophyConfig {
    private static ModConfigSpec.DoubleValue oathHeal;
    private static ModConfigSpec.IntValue oathStaggerTicks;
    private static ModConfigSpec.DoubleValue needleEssence;
    private static ModConfigSpec.DoubleValue waveReach;
    private static ModConfigSpec.DoubleValue waveSpeed;
    private static ModConfigSpec.DoubleValue waveDamage;

    private TrophyConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        TrophyTuning d = TrophyTuning.defaults();
        oathHeal = b.comment("Health that a parry with the Oath gives back.")
                .defineInRange("oathHeal", (double) d.oathHeal(), 0.0, 100.0);
        oathStaggerTicks = b.comment("Ticks that the Oath adds to the stagger of a parry.")
                .defineInRange("oathStaggerTicks", d.oathStaggerTicks(), 0, 200);
        needleEssence = b.comment("Essence won by each blow of the Veiled Needle that connects.")
                .defineInRange("veiledNeedleEssence", (double) d.needleEssence(), 0.0, 1000.0);
        waveReach = b.comment("Blocks that the ground wave of the Anvilbreaker runs, from a critical or a plunge.")
                .defineInRange("anvilbreakerWaveReach", d.waveReach(), 0.0, 16.0);
        waveSpeed = b.comment("Its speed in blocks per tick.")
                .defineInRange("anvilbreakerWaveSpeed", d.waveSpeed(), 0.1, 4.0);
        waveDamage = b.comment("Damage of that wave, as a share of the weapon's damage.")
                .defineInRange("anvilbreakerWaveDamage", (double) d.waveDamage(), 0.0, 10.0);
    }

    public static TrophyTuning tuning() {
        if (!ServerConfig.SPEC.isLoaded()) {
            return TrophyTuning.defaults();
        }
        return new TrophyTuning(oathHeal.get().floatValue(), oathStaggerTicks.get(), needleEssence.get().floatValue(),
                waveReach.get(), waveSpeed.get(), waveDamage.get().floatValue());
    }
}
