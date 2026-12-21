package dev.doomforge.sorcery.core;

import dev.doomforge.mobility.core.StaminaBar;

/** Visibility and placement rules for the essence bar HUD. */
public final class EssenceBar {
    public static final int VISIBLE_AFTER_CAST_TICKS = 40;

    private EssenceBar() {}

    public static boolean visible(boolean optionOn, float essence, float max, int ticksSinceCast) {
        return optionOn && max > 0 && (essence < max || ticksSinceCast < VISIBLE_AFTER_CAST_TICKS);
    }

    /** Pixels from the essence bar's bottom edge to the stamina bar's: a 5-pixel bar and a 2-pixel gap. */
    public static final int ABOVE_STAMINA = 7;

    /**
     * Pixels from the bottom of the screen to the bar's bottom edge: above the stamina bar when that
     * one shows, in its place otherwise. {@code vanillaHudHeight} is how far up the vanilla rows reach
     * this frame (see {@link StaminaBar#bottomOffset}).
     */
    public static int bottomOffset(boolean staminaBarVisible, int vanillaHudHeight) {
        return StaminaBar.bottomOffset(vanillaHudHeight) + (staminaBarVisible ? ABOVE_STAMINA : 0);
    }
}
