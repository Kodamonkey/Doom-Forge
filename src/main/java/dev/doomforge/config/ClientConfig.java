package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config (section {@code hud}). Must not reference client classes: it is registered from common code. */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    private static final boolean DEFAULT_SHOW_STAMINA = true;
    private static final ModConfigSpec.BooleanValue SHOW_STAMINA_OUTSIDE_BATTLE_MODE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("hud");
        SHOW_STAMINA_OUTSIDE_BATTLE_MODE = b
                .comment("Show a small stamina bar outside Epic Fight battle mode while stamina is not full.")
                .define("showStaminaOutsideBattleMode", DEFAULT_SHOW_STAMINA);
        b.pop();
        SPEC = b.build();
    }

    private ClientConfig() {}

    public static boolean showStaminaOutsideBattleMode() {
        return SPEC.isLoaded() ? SHOW_STAMINA_OUTSIDE_BATTLE_MODE.get() : DEFAULT_SHOW_STAMINA;
    }
}
