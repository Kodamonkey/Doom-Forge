package dev.doomforge.mobility.core;

/** When and where the HUD stamina bar shows. */
public final class StaminaBar {
    private StaminaBar() {}

    public static boolean visible(boolean optionOn, float stamina, float max) {
        return optionOn && max > 0f && stamina < max;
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

    /** Vanilla writes its messages with their lower edge this many pixels over the height of its rows. */
    private static final int MESSAGE_OVER_ROWS = 5;
    private static final int MESSAGE_GAP = 2;

    /**
     * How high the vanilla rows have to say they reach for a message to be written clear of our bars, the highest of
     * which reaches {@code barsTop} pixels from the bottom; 0 if none shows, and then nothing changes.
     */
    public static int heightForMessage(int vanillaHudHeight, int barsTop) {
        return Math.max(vanillaHudHeight, barsTop + MESSAGE_GAP - MESSAGE_OVER_ROWS);
    }
}
