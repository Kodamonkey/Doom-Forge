package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config (sections {@code hud}, {@code movement}, {@code camera}, {@code map} and those of each part). Must not reference client classes: it is registered from common code. */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    private static final boolean DEFAULT_SHOW_STAMINA = true;
    private static final boolean DEFAULT_SHOW_ESSENCE = true;
    private static final boolean DEFAULT_SHOW_THREATS = true;
    private static final boolean DEFAULT_SHOW_STREAK = true;
    private static final boolean DEFAULT_SHOW_HINTS = true;
    private static final boolean DEFAULT_RESPONSIVE_GROUND = true;
    private static final boolean DEFAULT_RESPONSIVE_AIR = true;
    private static final boolean DEFAULT_SHOULDER_CAMERA = true;
    private static final double DEFAULT_SHOULDER_OFFSET = 0.75;
    private static final int DEFAULT_IMPACT_PAUSE = 1;
    private static final ModConfigSpec.BooleanValue SHOW_STAMINA_BAR;
    private static final ModConfigSpec.BooleanValue SHOW_ESSENCE_BAR;
    private static final ModConfigSpec.BooleanValue SHOW_THREATS;
    private static final ModConfigSpec.BooleanValue SHOW_STREAK;
    private static final ModConfigSpec.BooleanValue SHOW_HINTS;
    private static final ModConfigSpec.BooleanValue RESPONSIVE_GROUND_MOVEMENT;
    private static final ModConfigSpec.BooleanValue RESPONSIVE_AIR_MOVEMENT;
    private static final ModConfigSpec.BooleanValue SHOULDER_CAMERA;
    private static final ModConfigSpec.DoubleValue SHOULDER_OFFSET;
    private static final ModConfigSpec.IntValue IMPACT_PAUSE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("hud");
        SHOW_STAMINA_BAR = b
                .comment("Show the stamina bar while stamina is not full.")
                .define("showStaminaBar", DEFAULT_SHOW_STAMINA);
        SHOW_ESSENCE_BAR = b
                .comment("Show the arcane essence bar while essence is not full and just after a cast.")
                .define("showEssenceBar", DEFAULT_SHOW_ESSENCE);
        SHOW_THREATS = b
                .comment("Draw an arc towards whoever is about to hit you from where you are not looking.")
                .define("showThreatArcs", DEFAULT_SHOW_THREATS);
        SHOW_STREAK = b
                .comment("Show the hits in a row that charge the critical, beside the stamina bar.")
                .define("showStreak", DEFAULT_SHOW_STREAK);
        SHOW_HINTS = b
                .comment("Show a few short pieces of advice, each only once, when they are of use.")
                .define("showHints", DEFAULT_SHOW_HINTS);
        b.pop();
        b.push("movement");
        RESPONSIVE_GROUND_MOVEMENT = b
                .comment("Start and stop walking at once on normal ground, at vanilla's top speed.",
                        "Off: vanilla acceleration and sliding.")
                .define("responsiveGroundMovement", DEFAULT_RESPONSIVE_GROUND);
        RESPONSIVE_AIR_MOVEMENT = b
                .comment("Fast air steering up to walking or sprinting speed (server value airResponsiveness).",
                        "Off: plain vanilla air movement, with no air control at all.")
                .define("responsiveAirMovement", DEFAULT_RESPONSIVE_AIR);
        b.pop();
        MapConfig.define(b);
        b.push("camera");
        SHOULDER_CAMERA = b
                .comment("In third person, put the camera behind the shoulder and show a crosshair on what you aim at.",
                        "It goes back to the middle while a wall is in the way.",
                        "Off: Minecraft's own third person.")
                .define("shoulderCamera", DEFAULT_SHOULDER_CAMERA);
        SHOULDER_OFFSET = b
                .comment("Blocks to the right. Below 0, over the left shoulder.")
                .defineInRange("shoulderOffset", DEFAULT_SHOULDER_OFFSET, -1.5, 1.5);
        IMPACT_PAUSE = b
                .comment("How long the drawing holds still when a blow lands: 0 not at all, 1 as designed, 2 twice as long.")
                .defineInRange("impactPause", DEFAULT_IMPACT_PAUSE, 0, 2);
        b.pop();
        SPEC = b.build();
    }

    private ClientConfig() {}

    public static boolean showStaminaBar() {
        return SPEC.isLoaded() ? SHOW_STAMINA_BAR.get() : DEFAULT_SHOW_STAMINA;
    }

    public static boolean showEssenceBar() {
        return SPEC.isLoaded() ? SHOW_ESSENCE_BAR.get() : DEFAULT_SHOW_ESSENCE;
    }

    public static boolean showThreatArcs() {
        return SPEC.isLoaded() ? SHOW_THREATS.get() : DEFAULT_SHOW_THREATS;
    }

    public static boolean showStreak() {
        return SPEC.isLoaded() ? SHOW_STREAK.get() : DEFAULT_SHOW_STREAK;
    }

    public static boolean showHints() {
        return SPEC.isLoaded() ? SHOW_HINTS.get() : DEFAULT_SHOW_HINTS;
    }

    public static boolean responsiveGroundMovement() {
        return SPEC.isLoaded() ? RESPONSIVE_GROUND_MOVEMENT.get() : DEFAULT_RESPONSIVE_GROUND;
    }

    public static boolean responsiveAirMovement() {
        return SPEC.isLoaded() ? RESPONSIVE_AIR_MOVEMENT.get() : DEFAULT_RESPONSIVE_AIR;
    }

    public static boolean shoulderCamera() {
        return SPEC.isLoaded() ? SHOULDER_CAMERA.get() : DEFAULT_SHOULDER_CAMERA;
    }

    /** Blocks to the right of the player's eyes. */
    public static double shoulderOffset() {
        return SPEC.isLoaded() ? SHOULDER_OFFSET.get() : DEFAULT_SHOULDER_OFFSET;
    }

    /** Times the pause of a blow that lands, from 0 to 2. */
    public static int impactPause() {
        return SPEC.isLoaded() ? IMPACT_PAUSE.get() : DEFAULT_IMPACT_PAUSE;
    }
}
