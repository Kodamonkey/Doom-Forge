package dev.doomforge.config;

import dev.doomforge.sorcery.core.ConvergenceTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The config entries of Convergence, in the sorcery section. */
record ConvergenceValues(ModConfigSpec.DoubleValue cost, ModConfigSpec.IntValue fuseTicks,
                         ModConfigSpec.IntValue fullTicks, ModConfigSpec.IntValue cancelTicks,
                         ModConfigSpec.IntValue cooldownTicks, ModConfigSpec.DoubleValue minDamage,
                         ModConfigSpec.DoubleValue maxDamage, ModConfigSpec.DoubleValue speed,
                         ModConfigSpec.DoubleValue range, ModConfigSpec.BooleanValue breaksBlocks) {
    static ConvergenceValues define(ModConfigSpec.Builder b, ConvergenceTuning d) {
        return new ConvergenceValues(
                b.comment("Essence cost of Convergence.")
                        .defineInRange("convergenceCost", (double) d.cost(), 0.0, 1000.0),
                b.comment("Ticks held until both lights fuse. Letting go before cancels it for free.")
                        .defineInRange("convergenceFuseTicks", d.fuseTicks(), 2, 200),
                b.comment("Ticks held until Convergence is at its strongest.")
                        .defineInRange("convergenceFullTicks", d.fullTicks(), 2, 400),
                b.comment("Holding Convergence longer than this many ticks cancels it.")
                        .defineInRange("convergenceCancelTicks", d.cancelTicks(), 2, 1200),
                b.comment("Ticks before Convergence can be cast again.")
                        .defineInRange("convergenceCooldownTicks", d.cooldownTicks(), 0, 12000),
                b.comment("Damage of a sphere launched as soon as it fuses.")
                        .defineInRange("convergenceMinDamage", (double) d.minDamage(), 0.0, 1000.0),
                b.comment("Damage of a sphere launched at its strongest.")
                        .defineInRange("convergenceMaxDamage", (double) d.maxDamage(), 0.0, 1000.0),
                b.comment("Speed of the sphere in blocks per tick. At least 0.1: a still sphere would never fade.")
                        .defineInRange("convergenceSpeed", d.speed(), 0.1, 5.0),
                b.comment("Distance in blocks after which the sphere fades.")
                        .defineInRange("convergenceRange", d.range(), 1.0, 160.0),
                b.comment("Let the sphere carve through blocks. Off: it stops at them.")
                        .define("convergenceBreaksBlocks", d.breaksBlocks()));
    }

    ConvergenceTuning read() {
        return new ConvergenceTuning(cost.get().floatValue(), fuseTicks.get(), fullTicks.get(), cancelTicks.get(),
                cooldownTicks.get(), minDamage.get().floatValue(), maxDamage.get().floatValue(), speed.get(),
                range.get(), breaksBlocks.get());
    }
}
