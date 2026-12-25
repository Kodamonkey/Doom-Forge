package dev.doomforge.config;

import dev.doomforge.mobility.core.MovesTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Wall jump, glide and dash jump; inside the mobility section. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class MovesConfig {
    private static ModConfigSpec.IntValue maxWallJumps;
    private static ModConfigSpec.DoubleValue wallJumpCost;
    private static ModConfigSpec.DoubleValue wallJumpUp;
    private static ModConfigSpec.DoubleValue wallJumpPush;
    private static ModConfigSpec.DoubleValue wallReach;
    private static ModConfigSpec.IntValue wallSteerTicks;
    private static ModConfigSpec.DoubleValue glideFall;
    private static ModConfigSpec.DoubleValue glideSpeed;
    private static ModConfigSpec.DoubleValue glideCostPerSecond;
    private static ModConfigSpec.IntValue dashJumpTicks;
    private static ModConfigSpec.DoubleValue dashJumpFactor;

    private MovesConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        MovesTuning d = MovesTuning.defaults();
        maxWallJumps = b.comment("Wall jumps per flight. 0 disables them.")
                .defineInRange("maxWallJumps", d.maxWallJumps(), 0, 20);
        wallJumpCost = b.comment("Stamina cost of a wall jump.")
                .defineInRange("wallJumpCost", (double) d.wallJumpCost(), 0.0, 100.0);
        wallJumpUp = b.comment("Upward velocity of a wall jump (a normal jump is 0.42).")
                .defineInRange("wallJumpUp", d.wallJumpUp(), 0.2, 1.0);
        wallJumpPush = b.comment("Speed away from the wall in blocks per tick.")
                .defineInRange("wallJumpPush", d.wallJumpPush(), 0.1, 1.5);
        wallReach = b.comment("How close a wall must be, in blocks from the player's side.")
                .defineInRange("wallReach", d.wallReach(), 0.05, 1.0);
        wallSteerTicks = b.comment("Ticks after a wall jump in which steering back into that wall does nothing.")
                .defineInRange("wallSteerTicks", d.wallSteerTicks(), 0, 20);
        glideFall = b.comment("Blocks per tick a player falls while gliding.")
                .defineInRange("glideFall", d.glideFall(), 0.04, 1.0);
        glideSpeed = b.comment("Blocks per tick a player goes forward while gliding.")
                .defineInRange("glideSpeed", d.glideSpeed(), 0.1, 1.5);
        glideCostPerSecond = b.comment("Stamina spent per second of glide.")
                .defineInRange("glideCostPerSecond", (double) d.glideCostPerSecond(), 0.0, 100.0);
        dashJumpTicks = b.comment("Ticks after a ground dash in which a jump keeps more of its speed.")
                .defineInRange("dashJumpTicks", d.dashJumpTicks(), 0, 20);
        dashJumpFactor = b.comment("How much faster that jump is until landing. 1 disables it.")
                .defineInRange("dashJumpFactor", d.dashJumpFactor(), 1.0, 3.0);
    }

    /** Only once the server config has loaded. */
    static MovesTuning tuning() {
        return new MovesTuning(maxWallJumps.get(), wallJumpCost.get().floatValue(), wallJumpUp.get(),
                wallJumpPush.get(), wallReach.get(), wallSteerTicks.get(), glideFall.get(), glideSpeed.get(),
                glideCostPerSecond.get().floatValue(), dashJumpTicks.get(), dashJumpFactor.get());
    }
}
