package dev.doomforge.sorcery.core;

/** Visibility and placement rules for the essence bar HUD. */
public final class EssenceBar {
    public static final int VISIBLE_AFTER_CAST_TICKS = 40;

    private EssenceBar() {}

    public static boolean visible(boolean optionOn, float essence, float max, int ticksSinceCast) {
        return optionOn && max > 0 && (essence < max || ticksSinceCast < VISIBLE_AFTER_CAST_TICKS);
    }

    /** Pixels from the bottom of the screen: above the stamina bar when shown, in its place otherwise. */
    public static int bottomOffset(boolean staminaBarVisible) {
        return staminaBarVisible ? 62 : 55;
    }
}
