package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config (sections {@code hud} and {@code movement}). Must not reference client classes: it is registered from common code. */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    private static final boolean DEFAULT_SHOW_STAMINA = true;
    private static final boolean DEFAULT_RESPONSIVE_GROUND = true;
    private static final boolean DEFAULT_RESPONSIVE_AIR = true;
    private static final ModConfigSpec.BooleanValue SHOW_STAMINA_OUTSIDE_BATTLE_MODE;
    private static final ModConfigSpec.BooleanValue RESPONSIVE_GROUND_MOVEMENT;
    private static final ModConfigSpec.BooleanValue RESPONSIVE_AIR_MOVEMENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("hud");
        SHOW_STAMINA_OUTSIDE_BATTLE_MODE = b
                .comment("Show a small stamina bar outside Epic Fight battle mode while stamina is not full.")
                .define("showStaminaOutsideBattleMode", DEFAULT_SHOW_STAMINA);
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
        SPEC = b.build();
    }

    private ClientConfig() {}

    public static boolean showStaminaOutsideBattleMode() {
        return SPEC.isLoaded() ? SHOW_STAMINA_OUTSIDE_BATTLE_MODE.get() : DEFAULT_SHOW_STAMINA;
    }

    public static boolean responsiveGroundMovement() {
        return SPEC.isLoaded() ? RESPONSIVE_GROUND_MOVEMENT.get() : DEFAULT_RESPONSIVE_GROUND;
    }

    public static boolean responsiveAirMovement() {
        return SPEC.isLoaded() ? RESPONSIVE_AIR_MOVEMENT.get() : DEFAULT_RESPONSIVE_AIR;
    }
}
