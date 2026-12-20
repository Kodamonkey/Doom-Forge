package dev.doomforge.mobility.core;

/** When the HUD stamina bar shows. */
public final class StaminaBar {
    private StaminaBar() {}

    public static boolean visible(boolean optionOn, boolean battleMode, float stamina, float max) {
        return optionOn && !battleMode && max > 0f && stamina < max;
    }
}
