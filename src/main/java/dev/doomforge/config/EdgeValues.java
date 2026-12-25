package dev.doomforge.config;

import dev.doomforge.sorcery.core.EdgeTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The config entries of the Arcane Edge, in the sorcery section. */
record EdgeValues(ModConfigSpec.DoubleValue cost, ModConfigSpec.IntValue durationTicks,
                  ModConfigSpec.IntValue cooldownTicks, ModConfigSpec.DoubleValue bonusDamage,
                  ModConfigSpec.DoubleValue cutDamage, ModConfigSpec.DoubleValue cutRange,
                  ModConfigSpec.DoubleValue cutSpeed, ModConfigSpec.DoubleValue cutHalfWidth) {
    static EdgeValues define(ModConfigSpec.Builder b, EdgeTuning d) {
        return new EdgeValues(
                b.comment("Essence spent on the Arcane Edge.")
                        .defineInRange("arcaneEdgeCost", (double) d.cost(), 0.0, 1000.0),
                b.comment("Ticks the blade stays lit.")
                        .defineInRange("arcaneEdgeTicks", d.durationTicks(), 1, 12000),
                b.comment("Ticks before the Arcane Edge can be cast again, counted from the cast.")
                        .defineInRange("arcaneEdgeCooldownTicks", d.cooldownTicks(), 0, 12000),
                b.comment("Damage added to each blow of the lit weapon.")
                        .defineInRange("arcaneEdgeBonusDamage", (double) d.bonusDamage(), 0.0, 1000.0),
                b.comment("Damage of the cut thrown by the third hit and the critical.")
                        .defineInRange("arcaneCutDamage", (double) d.cutDamage(), 0.0, 1000.0),
                b.comment("Blocks that cut flies.")
                        .defineInRange("arcaneCutRange", d.cutRange(), 1.0, 64.0),
                b.comment("Its speed in blocks per tick.")
                        .defineInRange("arcaneCutSpeed", d.cutSpeed(), 0.1, 4.0),
                b.comment("Blocks from its middle to each end.")
                        .defineInRange("arcaneCutHalfWidth", d.cutHalfWidth(), 0.2, 5.0));
    }

    EdgeTuning read() {
        return new EdgeTuning(cost.get().floatValue(), durationTicks.get(), cooldownTicks.get(),
                bonusDamage.get().floatValue(), cutDamage.get().floatValue(), cutRange.get(), cutSpeed.get(),
                cutHalfWidth.get());
    }
}
