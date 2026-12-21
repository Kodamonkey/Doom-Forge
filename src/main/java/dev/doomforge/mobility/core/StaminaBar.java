package dev.doomforge.mobility.core;

/** When and where the HUD stamina bar shows. */
public final class StaminaBar {
    private StaminaBar() {}

    public static boolean visible(boolean optionOn, boolean battleMode, float stamina, float max) {
        return optionOn && !battleMode && max > 0f && stamina < max;
    }

    /** Vanilla never draws the selected item name lower than this many pixels from the bottom. */
    public static final int ITEM_NAME_MIN_HEIGHT = 59;

    /**
     * Pixels from the bottom of the screen to the bar's bottom edge. {@code vanillaHudHeight} is how
     * far up the vanilla rows reach this frame (the larger of the GUI's left and right heights after
     * the air row). Vanilla draws the selected item name at {@code max(vanillaHudHeight, 59)}, so the
     * bar sits one pixel above that, clear of hearts, armor, food, air and the item name.
     */
    public static int bottomOffset(int vanillaHudHeight) {
        return Math.max(vanillaHudHeight, ITEM_NAME_MIN_HEIGHT) + 1;
    }
}
