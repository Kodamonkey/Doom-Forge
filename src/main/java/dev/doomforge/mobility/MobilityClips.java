package dev.doomforge.mobility;

import dev.doomforge.DoomForge;

/** Names of the movement animations. */
public final class MobilityClips {
    public static final String DASH_FORWARD = id("dash_forward");
    public static final String DASH_BACK = id("dash_back");
    public static final String DASH_RIGHT = id("dash_right");
    public static final String DASH_LEFT = id("dash_left");
    public static final String DOUBLE_JUMP = id("double_jump");
    public static final String HARD_LANDING = id("hard_landing");

    private MobilityClips() {
    }

    private static String id(String name) {
        return DoomForge.MOD_ID + ":" + name;
    }
}
