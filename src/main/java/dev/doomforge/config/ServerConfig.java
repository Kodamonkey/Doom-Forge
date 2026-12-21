package dev.doomforge.config;

import dev.doomforge.mobility.core.MobilityTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config (section {@code mobility}); one key per {@link MobilityTuning} component. */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue REQUIRE_BATTLE_MODE;
    private static final ModConfigSpec.IntValue MAX_AIR_JUMPS;
    private static final ModConfigSpec.IntValue MAX_AIR_DASHES;
    private static final ModConfigSpec.IntValue MIN_TICKS_BETWEEN_MOVES;
    private static final ModConfigSpec.IntValue MIN_AIR_TICKS;
    private static final ModConfigSpec.IntValue SERVER_TIMING_SLACK;
    private static final ModConfigSpec.DoubleValue DOUBLE_JUMP_COST;
    private static final ModConfigSpec.DoubleValue DASH_COST;
    private static final ModConfigSpec.DoubleValue DOUBLE_JUMP_VELOCITY;
    private static final ModConfigSpec.DoubleValue DASH_SPEED;
    private static final ModConfigSpec.IntValue DASH_TICKS;
    private static final ModConfigSpec.DoubleValue DASH_EXIT_SPEED;
    private static final ModConfigSpec.IntValue DASH_I_FRAME_TICKS;
    private static final ModConfigSpec.DoubleValue AIR_CONTROL_BOOST;
    private static final ModConfigSpec.DoubleValue AIR_CONTROL_MAX_SPEED;
    private static final ModConfigSpec.IntValue GROUND_DASH_COOLDOWN_TICKS;

    static {
        MobilityTuning d = MobilityTuning.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("mobility");
        REQUIRE_BATTLE_MODE = b.comment("Only allow double jump and dash in Epic Fight battle mode.")
                .define("requireBattleMode", d.requireBattleMode());
        MAX_AIR_JUMPS = b.comment("Double jumps per flight. 0 disables the double jump.")
                .defineInRange("maxAirJumps", d.maxAirJumps(), 0, 3);
        MAX_AIR_DASHES = b.comment("Dashes per flight started in the air. 0 disables the air dash; the ground dash is not limited by charges.")
                .defineInRange("maxAirDashes", d.maxAirDashes(), 0, 3);
        MIN_TICKS_BETWEEN_MOVES = b.comment("Minimum ticks between two mobility moves.")
                .defineInRange("minTicksBetweenMoves", d.minTicksBetweenMoves(), 0, 40);
        MIN_AIR_TICKS = b.comment("Ticks in the air before a double jump is allowed (client only). 0 disables the check.")
                .defineInRange("minAirTicks", d.minAirTicks(), 0, 10);
        SERVER_TIMING_SLACK = b.comment("Ticks of tolerance the server grants on the minimum gap between moves.")
                .defineInRange("serverTimingSlack", d.serverTimingSlack(), 0, 10);
        DOUBLE_JUMP_COST = b.comment("Stamina cost of a double jump (Epic Fight's default maximum is 15).")
                .defineInRange("doubleJumpCost", (double) d.doubleJumpCost(), 0.0, 100.0);
        DASH_COST = b.comment("Stamina cost of a dash, on the ground or in the air.")
                .defineInRange("airDashCost", (double) d.airDashCost(), 0.0, 100.0);
        DOUBLE_JUMP_VELOCITY = b.comment("Upward velocity of a double jump (a normal jump is 0.42).")
                .defineInRange("doubleJumpVelocity", d.doubleJumpVelocity(), 0.2, 1.0);
        DASH_SPEED = b.comment("Dash speed in blocks per tick.")
                .defineInRange("dashSpeed", d.dashSpeed(), 0.2, 2.0);
        DASH_TICKS = b.comment("Duration of the sustained dash impulse, in ticks.")
                .defineInRange("dashTicks", d.dashTicks(), 1, 10);
        DASH_EXIT_SPEED = b.comment("Maximum horizontal speed (blocks per tick) when the dash ends.")
                .defineInRange("dashExitSpeed", d.dashExitSpeed(), 0.0, 1.0);
        DASH_I_FRAME_TICKS = b.comment("Ticks of invulnerability after an accepted dash.")
                .defineInRange("dashIFrameTicks", d.dashIFrameTicks(), 0, 20);
        AIR_CONTROL_BOOST = b.comment("Extra air acceleration toward the input direction.")
                .defineInRange("airControlBoost", d.airControlBoost(), 0.0, 0.05);
        AIR_CONTROL_MAX_SPEED = b.comment("Safety cap on horizontal speed for air control, in blocks per tick.")
                .defineInRange("airControlMaxSpeed", d.airControlMaxSpeed(), 0.1, 1.0);
        GROUND_DASH_COOLDOWN_TICKS = b.comment("Minimum ticks between two dashes started on the ground.")
                .defineInRange("groundDashCooldownTicks", d.groundDashCooldownTicks(), 0, 40);
        b.pop();
        SPEC = b.build();
    }

    private ServerConfig() {
    }

    /** The current tuning; the built-in defaults until the config file has been loaded. */
    public static MobilityTuning tuning() {
        if (!SPEC.isLoaded()) {
            return MobilityTuning.defaults();
        }
        return new MobilityTuning(
                REQUIRE_BATTLE_MODE.get(), MAX_AIR_JUMPS.get(), MAX_AIR_DASHES.get(),
                MIN_TICKS_BETWEEN_MOVES.get(), MIN_AIR_TICKS.get(), SERVER_TIMING_SLACK.get(),
                DOUBLE_JUMP_COST.get().floatValue(), DASH_COST.get().floatValue(),
                DOUBLE_JUMP_VELOCITY.get(), DASH_SPEED.get(), DASH_TICKS.get(), DASH_EXIT_SPEED.get(),
                DASH_I_FRAME_TICKS.get(), AIR_CONTROL_BOOST.get(), AIR_CONTROL_MAX_SPEED.get(),
                GROUND_DASH_COOLDOWN_TICKS.get());
    }
}
