package dev.doomforge.config;

import dev.doomforge.sorcery.core.FarnessTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The config entries of Farness, in the sorcery section. */
record FarnessValues(ModConfigSpec.DoubleValue startCost, ModConfigSpec.DoubleValue costPerSecond,
                     ModConfigSpec.IntValue cooldownTicks, ModConfigSpec.DoubleValue radius) {
    static FarnessValues define(ModConfigSpec.Builder b, FarnessTuning d) {
        return new FarnessValues(
                b.comment("Essence spent on raising Farness.")
                        .defineInRange("farnessStartCost", (double) d.startCost(), 0.0, 1000.0),
                b.comment("Essence Farness drinks per second while it is held.")
                        .defineInRange("farnessCostPerSecond", (double) d.costPerSecond(), 0.0, 1000.0),
                b.comment("Ticks before Farness can be raised again.")
                        .defineInRange("farnessCooldownTicks", d.cooldownTicks(), 0, 1200),
                b.comment("Distance in blocks at which whatever approaches starts to slow down.")
                        .defineInRange("farnessRadius", d.radius(), 1.0, 16.0));
    }

    FarnessTuning read() {
        return new FarnessTuning(startCost.get().floatValue(), costPerSecond.get().floatValue(), cooldownTicks.get(),
                radius.get());
    }
}
