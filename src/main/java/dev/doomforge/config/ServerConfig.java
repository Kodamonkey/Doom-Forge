package dev.doomforge.config;

import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.core.WeaponProfile;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.Swiftness;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.stamina.core.StaminaTuning;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config (sections {@code mobility}, {@code sorcery}, {@code combat} and {@code gear}); one key per
 * {@link MobilityTuning}, {@link SorceryTuning} and {@link ComboTuning} component. NeoForge syncs
 * server configs to clients, so client prediction reads the same values.
 */
public final class ServerConfig {
    public static final ModConfigSpec SPEC;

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
    private static final ModConfigSpec.DoubleValue AIR_RESPONSIVENESS;
    private static final ModConfigSpec.IntValue GROUND_DASH_COOLDOWN_TICKS;
    private static final ModConfigSpec.DoubleValue MOVE_SPEED_BONUS;

    private static final ModConfigSpec.BooleanValue SORCERY_ENABLED;
    private static final ModConfigSpec.DoubleValue MAX_ESSENCE;
    private static final ModConfigSpec.DoubleValue REGEN_PER_SECOND;
    private static final ModConfigSpec.IntValue REGEN_DELAY_TICKS;
    private static final ModConfigSpec.DoubleValue BOLT_MIN_COST;
    private static final ModConfigSpec.DoubleValue BOLT_MAX_COST;
    private static final ModConfigSpec.DoubleValue BOLT_MIN_DAMAGE;
    private static final ModConfigSpec.DoubleValue BOLT_MAX_DAMAGE;
    private static final ModConfigSpec.IntValue BOLT_CHARGE_TICKS;
    private static final ModConfigSpec.IntValue BOLT_CANCEL_TICKS;
    private static final ModConfigSpec.IntValue BOLT_COOLDOWN_TICKS;
    private static final ModConfigSpec.DoubleValue BOLT_SPEED;
    private static final ModConfigSpec.DoubleValue BOLT_RANGE;
    private static final ModConfigSpec.DoubleValue AEGIS_COST;
    private static final ModConfigSpec.IntValue AEGIS_TICKS;
    private static final ModConfigSpec.IntValue AEGIS_COOLDOWN_TICKS;
    private static final ModConfigSpec.DoubleValue AEGIS_CONE_DEGREES;
    private static final ModConfigSpec.DoubleValue REPULSION_COST;
    private static final ModConfigSpec.IntValue REPULSION_COOLDOWN_TICKS;
    private static final ModConfigSpec.DoubleValue REPULSION_RADIUS;
    private static final ModConfigSpec.DoubleValue REPULSION_HORIZONTAL;
    private static final ModConfigSpec.DoubleValue REPULSION_VERTICAL;
    private static final ModConfigSpec.DoubleValue REPULSION_DAMAGE;
    private static final ModConfigSpec.DoubleValue AIM_TOLERANCE_DEGREES;
    private static final ModConfigSpec.IntValue CHARGE_SLACK_TICKS;
    private static final FarnessValues FARNESS;
    private static final ConvergenceValues CONVERGENCE;
    private static final EdgeValues EDGE;

    private static final ModConfigSpec.BooleanValue COMBAT_ENABLED;
    private static final List<HitValues> HITS;
    private static final ModConfigSpec.IntValue CHAIN_WINDOW_TICKS;
    private static final ModConfigSpec.DoubleValue REACH_BONUS;
    private static final ModConfigSpec.DoubleValue ARC_DEGREES;
    private static final ModConfigSpec.DoubleValue SECONDARY_DAMAGE;
    private static final ModConfigSpec.IntValue COMBAT_SLACK_TICKS;
    private static final ModConfigSpec.BooleanValue NEW_CORE;
    private static final ProfileValues HEAVY;
    private static final ProfileValues LIGHT;
    private static final ModConfigSpec.DoubleValue STAMINA_MAX;
    private static final ModConfigSpec.IntValue STAMINA_REGEN_DELAY_TICKS;
    private static final ModConfigSpec.DoubleValue STAMINA_REGEN_PER_SECOND;

    private static final ModConfigSpec.DoubleValue VESPERITE_SET_REGEN;

    private static final double DEFAULT_SET_REGEN = 0.25;

    /** The config entries of one hit of the combo. */
    private record HitValues(ModConfigSpec.IntValue impact, ModConfigSpec.IntValue duration,
                             ModConfigSpec.DoubleValue damage, ModConfigSpec.DoubleValue knockback) {
        static HitValues define(ModConfigSpec.Builder b, String name, HitSpec d) {
            return new HitValues(
                    b.comment("Tick of the hit on which it lands. Always before its duration ends.")
                            .defineInRange(name + "Impact", d.impactTick(), 0, 40),
                    b.comment("Total ticks of the hit.")
                            .defineInRange(name + "Duration", d.durationTicks(), 1, 60),
                    b.comment("Damage of the hit, as a share of the weapon's damage.")
                            .defineInRange(name + "Damage", tidy(d.damageFraction()), 0.0, 10.0),
                    b.comment("Knockback of the hit, before enchantments.")
                            .defineInRange(name + "Knockback", tidy(d.knockback()), 0.0, 5.0));
        }

        HitSpec read() {
            return new HitSpec(impact.get(), duration.get(), damage.get().floatValue(), knockback.get().floatValue());
        }

        /** 1.1f as the double 1.1, not 1.10000002384, so the file stays readable. */
        private static double tidy(float value) {
            return Double.parseDouble(Float.toString(value));
        }
    }

    static {
        MobilityTuning d = MobilityTuning.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("mobility");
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
        DOUBLE_JUMP_COST = b.comment("Stamina cost of a double jump.")
                .defineInRange("doubleJumpCost", (double) d.doubleJumpCost(), 0.0, 100.0);
        // It was "airDashCost" when a dash cost twice as much: with another name, no world stays with the old price.
        DASH_COST = b.comment("Stamina cost of a dash, on the ground or in the air.")
                .defineInRange("dashCost", (double) d.airDashCost(), 0.0, 100.0);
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
        AIR_RESPONSIVENESS = b.comment("How fast air control steers toward the input each tick (0 = none, 1 = at once).",
                        "It reaches walking or sprinting speed in the air but never adds speed above it.")
                .defineInRange("airResponsiveness", d.airResponsiveness(), 0.0, 1.0);
        GROUND_DASH_COOLDOWN_TICKS = b.comment("Minimum ticks between two dashes started on the ground.")
                .defineInRange("groundDashCooldownTicks", d.groundDashCooldownTicks(), 0, 40);
        MOVE_SPEED_BONUS = b.comment("How much faster than in Minecraft players walk and run (0.2 = 20% faster). 0: as in Minecraft.")
                .defineInRange("moveSpeedBonus", Swiftness.BONUS, 0.0, 1.0);
        MovesConfig.define(b);
        b.pop();

        SorceryTuning s = SorceryTuning.defaults();
        b.push("sorcery");
        SORCERY_ENABLED = b.comment("Allow players to cast spells.")
                .define("sorceryEnabled", s.enabled());
        MAX_ESSENCE = b.comment("Maximum arcane essence.")
                .defineInRange("maxEssence", (double) s.maxEssence(), 10.0, 1000.0);
        REGEN_PER_SECOND = b.comment("Essence regained per second.")
                .defineInRange("regenPerSecond", (double) s.regenPerSecond(), 0.0, 100.0);
        REGEN_DELAY_TICKS = b.comment("Ticks after a cast before essence starts to regenerate.")
                .defineInRange("regenDelayTicks", s.regenDelayTicks(), 0, 200);
        BOLT_MIN_COST = b.comment("Essence cost of an uncharged arcane bolt.")
                .defineInRange("boltMinCost", (double) s.boltMinCost(), 0.0, 4.0 * s.boltMinCost());
        BOLT_MAX_COST = b.comment("Essence cost of a fully charged arcane bolt.")
                .defineInRange("boltMaxCost", (double) s.boltMaxCost(), 0.0, 4.0 * s.boltMaxCost());
        BOLT_MIN_DAMAGE = b.comment("Damage of an uncharged arcane bolt.")
                .defineInRange("boltMinDamage", (double) s.boltMinDamage(), 0.0, 4.0 * s.boltMinDamage());
        BOLT_MAX_DAMAGE = b.comment("Damage of a fully charged arcane bolt.")
                .defineInRange("boltMaxDamage", (double) s.boltMaxDamage(), 0.0, 4.0 * s.boltMaxDamage());
        BOLT_CHARGE_TICKS = b.comment("Ticks to fully charge the arcane bolt.")
                .defineInRange("boltChargeTicks", s.boltChargeTicks(), 0, 4 * s.boltChargeTicks());
        BOLT_CANCEL_TICKS = b.comment("Holding the bolt charge longer than this many ticks cancels it.")
                .defineInRange("boltCancelTicks", s.boltCancelTicks(), 0, 4 * s.boltCancelTicks());
        BOLT_COOLDOWN_TICKS = b.comment("Ticks before the arcane bolt can be cast again.")
                .defineInRange("boltCooldownTicks", s.boltCooldownTicks(), 0, 4 * s.boltCooldownTicks());
        BOLT_SPEED = b.comment("Arcane bolt speed in blocks per tick. At least 0.1: a still bolt would never fade.")
                .defineInRange("boltSpeed", s.boltSpeed(), BoltMath.MIN_SPEED, 4.0 * s.boltSpeed());
        BOLT_RANGE = b.comment("Distance in blocks after which the arcane bolt fades.")
                .defineInRange("boltRange", s.boltRange(), 0.0, 4.0 * s.boltRange());
        AEGIS_COST = b.comment("Essence cost of the aegis.")
                .defineInRange("aegisCost", (double) s.aegisCost(), 0.0, 4.0 * s.aegisCost());
        AEGIS_TICKS = b.comment("Ticks the aegis stays up. At least 1, so a paid aegis is always raised.")
                .defineInRange("aegisTicks", s.aegisTicks(), 1, 4 * s.aegisTicks());
        AEGIS_COOLDOWN_TICKS = b.comment("Ticks before the aegis can be cast again.")
                .defineInRange("aegisCooldownTicks", s.aegisCooldownTicks(), 0, 4 * s.aegisCooldownTicks());
        AEGIS_CONE_DEGREES = b.comment("Full width in degrees of the cone the aegis protects, centered on the facing.")
                .defineInRange("aegisConeDegrees", s.aegisConeDegrees(), 0.0, 360.0);
        REPULSION_COST = b.comment("Essence cost of the repulsion.")
                .defineInRange("repulsionCost", (double) s.repulsionCost(), 0.0, 4.0 * s.repulsionCost());
        REPULSION_COOLDOWN_TICKS = b.comment("Ticks before the repulsion can be cast again.")
                .defineInRange("repulsionCooldownTicks", s.repulsionCooldownTicks(), 0, 4 * s.repulsionCooldownTicks());
        REPULSION_RADIUS = b.comment("Radius in blocks of the repulsion.")
                .defineInRange("repulsionRadius", s.repulsionRadius(), 0.0, 4.0 * s.repulsionRadius());
        REPULSION_HORIZONTAL = b.comment("Horizontal push of the repulsion, in blocks per tick.")
                .defineInRange("repulsionHorizontal", s.repulsionHorizontal(), 0.0, 4.0 * s.repulsionHorizontal());
        REPULSION_VERTICAL = b.comment("Upward push of the repulsion, in blocks per tick.")
                .defineInRange("repulsionVertical", s.repulsionVertical(), 0.0, 4.0 * s.repulsionVertical());
        REPULSION_DAMAGE = b.comment("Damage of the repulsion.")
                .defineInRange("repulsionDamage", (double) s.repulsionDamage(), 0.0, 4.0 * s.repulsionDamage());
        AIM_TOLERANCE_DEGREES = b.comment("Largest angle in degrees between the client's aim and the server's look that is accepted.")
                .defineInRange("aimToleranceDegrees", s.aimToleranceDegrees(), 0.0, 180.0);
        CHARGE_SLACK_TICKS = b.comment("Ticks of tolerance the server grants on the bolt charge time the client reports.")
                .defineInRange("chargeSlackTicks", s.chargeSlackTicks(), 0, 20);
        FARNESS = FarnessValues.define(b, s.farness());
        CONVERGENCE = ConvergenceValues.define(b, s.convergence());
        EDGE = EdgeValues.define(b, s.edge());
        b.pop();

        ComboTuning c = ComboTuning.defaults();
        b.push("combat");
        COMBAT_ENABLED = b.comment("Use DoomForge's own sword combo. Off: the sword works as in Minecraft.")
                .define("combatEnabled", c.enabled());
        List<HitValues> hits = new ArrayList<>();
        for (int i = 0; i < c.hitCount(); i++) {
            hits.add(HitValues.define(b, "hit" + (i + 1), c.hit(i)));
        }
        HITS = List.copyOf(hits);
        CHAIN_WINDOW_TICKS = b.comment("Ticks after a hit ends during which the next click continues the combo.")
                .defineInRange("chainWindowTicks", c.chainWindowTicks(), 0, 100);
        REACH_BONUS = b.comment("Blocks added to the player's entity interaction range (3 by default) for combo hits.")
                .defineInRange("reachBonus", c.reachBonus(), 0.0, 4.0);
        ARC_DEGREES = b.comment("Full width in degrees of the arc a hit covers, centered on the look.")
                .defineInRange("arcDegrees", c.arcDegrees(), 0.0, 360.0);
        SECONDARY_DAMAGE = b.comment("Share of the hit's damage dealt to the targets that are not aimed at.")
                .defineInRange("secondaryDamage", HitValues.tidy(c.secondaryFraction()), 0.0, 1.0);
        COMBAT_SLACK_TICKS = b.comment("Ticks of tolerance the server grants on the combo's chain window.")
                .defineInRange("combatSlackTicks", c.serverSlackTicks(), 0, 10);
        NEW_CORE = b.comment("Unfinished: the new way of moving and fighting (roll, beat, strikes out of a dash, perfect parry).")
                .define("newCore", false);
        HEAVY = ProfileValues.define(b, "heavy", "doomforge:heavy_weapons", WeaponProfile.defaults(WeaponKind.HEAVY));
        LIGHT = ProfileValues.define(b, "light", "doomforge:light_weapons", WeaponProfile.defaults(WeaponKind.LIGHT));
        StaminaTuning st = StaminaTuning.defaults();
        STAMINA_MAX = b.comment("Maximum stamina.")
                .defineInRange("staminaMax", (double) st.max(), 1.0, 100.0);
        STAMINA_REGEN_DELAY_TICKS = b.comment("Ticks without spending before stamina starts to come back.")
                .defineInRange("staminaRegenDelayTicks", st.regenDelayTicks(), 0, 200);
        STAMINA_REGEN_PER_SECOND = b.comment("Stamina regained per second.")
                .defineInRange("staminaRegenPerSecond", (double) st.regenPerSecond(), 0.0, 100.0);
        GuardConfig.define(b);
        PlungeConfig.define(b);
        TrophyConfig.define(b);
        b.pop();

        b.push("gear");
        VESPERITE_SET_REGEN = b.comment("Extra essence regeneration while wearing the four pieces of vesperite armor (0.25 = 25% more).")
                .defineInRange("vesperiteSetRegen", DEFAULT_SET_REGEN, 0.0, 10.0);
        b.pop();
        FoeConfig.define(b);
        StealthConfig.define(b);
        ParkourConfig.define(b);
        GraveConfig.define(b);
        ProgressConfig.define(b);
        MurkConfig.define(b);
        RuinConfig.define(b);
        FoundryConfig.define(b);
        RivalConfig.define(b);
        SwornConfig.define(b);
        GormConfig.define(b);
        BestiaryConfig.define(b);
        CandleConfig.define(b);
        DeepConfig.define(b);
        SagaConfig.define(b);
        StoryConfig.define(b);
        LessonConfig.define(b);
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
                MAX_AIR_JUMPS.get(), MAX_AIR_DASHES.get(),
                MIN_TICKS_BETWEEN_MOVES.get(), MIN_AIR_TICKS.get(), SERVER_TIMING_SLACK.get(),
                DOUBLE_JUMP_COST.get().floatValue(), DASH_COST.get().floatValue(),
                DOUBLE_JUMP_VELOCITY.get(), DASH_SPEED.get(), DASH_TICKS.get(), DASH_EXIT_SPEED.get(),
                DASH_I_FRAME_TICKS.get(), AIR_RESPONSIVENESS.get(),
                GROUND_DASH_COOLDOWN_TICKS.get(), MovesConfig.tuning());
    }

    /** The share added to the speed at which players walk and run. */
    public static double moveSpeedBonus() {
        return SPEC.isLoaded() ? MOVE_SPEED_BONUS.get() : Swiftness.BONUS;
    }

    /** The current sorcery tuning; the built-in defaults until the config file has been loaded. */
    public static SorceryTuning sorcery() {
        if (!SPEC.isLoaded()) {
            return SorceryTuning.defaults();
        }
        return new SorceryTuning(
                SORCERY_ENABLED.get(), MAX_ESSENCE.get().floatValue(), REGEN_PER_SECOND.get().floatValue(),
                REGEN_DELAY_TICKS.get(),
                BOLT_MIN_COST.get().floatValue(), BOLT_MAX_COST.get().floatValue(),
                BOLT_MIN_DAMAGE.get().floatValue(), BOLT_MAX_DAMAGE.get().floatValue(),
                BOLT_CHARGE_TICKS.get(), BOLT_CANCEL_TICKS.get(), BOLT_COOLDOWN_TICKS.get(),
                BOLT_SPEED.get(), BOLT_RANGE.get(),
                AEGIS_COST.get().floatValue(), AEGIS_TICKS.get(), AEGIS_COOLDOWN_TICKS.get(),
                AEGIS_CONE_DEGREES.get(),
                REPULSION_COST.get().floatValue(), REPULSION_COOLDOWN_TICKS.get(), REPULSION_RADIUS.get(),
                REPULSION_HORIZONTAL.get(), REPULSION_VERTICAL.get(), REPULSION_DAMAGE.get().floatValue(),
                AIM_TOLERANCE_DEGREES.get(), CHARGE_SLACK_TICKS.get(),
                FARNESS.read(), CONVERGENCE.read(), EDGE.read());
    }

    /** The current combat tuning; the built-in defaults until the config file has been loaded. */
    public static ComboTuning combat() {
        if (!SPEC.isLoaded()) {
            return ComboTuning.defaults();
        }
        return new ComboTuning(COMBAT_ENABLED.get(), HITS.stream().map(HitValues::read).toList(),
                CHAIN_WINDOW_TICKS.get(), REACH_BONUS.get(), ARC_DEGREES.get(),
                SECONDARY_DAMAGE.get().floatValue(), COMBAT_SLACK_TICKS.get());
    }

    /** The combat switch alone, for those who ask on every tick. */
    public static boolean combatEnabled() {
        return !SPEC.isLoaded() || COMBAT_ENABLED.get();
    }

    /** Whether the new core of movement and combat is on. Off, everything plays as it always has. */
    public static boolean newCore() {
        return SPEC.isLoaded() && NEW_CORE.get();
    }

    /** The combo as this kind of weapon plays it. For a player's hit use {@code CombatWeapons.tuning}. */
    public static ComboTuning combat(WeaponKind kind) {
        return profile(kind).apply(combat());
    }

    /** How this kind of weapon changes a hit. */
    static WeaponProfile profile(WeaponKind kind) {
        return !SPEC.isLoaded() ? WeaponProfile.defaults(kind) : switch (kind) {
            case NORMAL -> WeaponProfile.defaults(kind);
            case HEAVY -> HEAVY.read();
            case LIGHT -> LIGHT.read();
        };
    }

    /** The current stamina tuning; the built-in defaults until the config file has been loaded. */
    public static StaminaTuning stamina() {
        if (!SPEC.isLoaded()) {
            return StaminaTuning.defaults();
        }
        return new StaminaTuning(STAMINA_MAX.get().floatValue(), STAMINA_REGEN_DELAY_TICKS.get(),
                STAMINA_REGEN_PER_SECOND.get().floatValue());
    }

    /** Extra share of essence regeneration for the full vesperite armor. */
    public static double vesperiteSetRegen() {
        return SPEC.isLoaded() ? VESPERITE_SET_REGEN.get() : DEFAULT_SET_REGEN;
    }
}
