package dev.doomforge.mobility;

import dev.doomforge.DoomForge;
import dev.doomforge.mobility.core.Heading;

/** Names of the movement animations. */
public final class MobilityClips {
    public static final String DASH_FORWARD = id("dash_forward");
    public static final String DASH_BACK = id("dash_back");
    public static final String DASH_RIGHT = id("dash_right");
    public static final String DASH_LEFT = id("dash_left");
    public static final String DOUBLE_JUMP = id("double_jump");
    public static final String HARD_LANDING = id("hard_landing");

    /** Ticks a dash clip goes on after the push, while the player brakes. */
    private static final int BRAKING = 6;

    private MobilityClips() {
    }

    public static String dash(Heading heading) {
        return switch (heading) {
            case FORWARD -> DASH_FORWARD;
            case BACK -> DASH_BACK;
            case LEFT -> DASH_LEFT;
            case RIGHT -> DASH_RIGHT;
        };
    }

    /** Length of a dash clip whose push takes this long. The end of the push is the clip's contact. */
    public static int dashDuration(int dashTicks) {
        return dashTicks + BRAKING;
    }

    private static String id(String name) {
        return DoomForge.MOD_ID + ":" + name;
    }
}
