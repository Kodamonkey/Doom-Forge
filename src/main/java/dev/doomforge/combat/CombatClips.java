package dev.doomforge.combat;

import dev.doomforge.DoomForge;

/** Names of the combat animations. */
public final class CombatClips {
    private CombatClips() {
    }

    /** The clip of hit number {@code index} (from 0) of the combo. */
    public static String hit(int index) {
        return DoomForge.MOD_ID + ":sword_slash_" + (index + 1);
    }
}
