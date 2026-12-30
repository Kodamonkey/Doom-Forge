package dev.doomforge.mobility;

import dev.doomforge.DoomForge;
import dev.doomforge.mobility.core.Heading;
import java.util.Set;

/** Names of the movement animations. */
public final class MobilityClips {
    public static final String DASH_FORWARD = id("dash_forward");
    public static final String DASH_BACK = id("dash_back");
    public static final String DASH_RIGHT = id("dash_right");
    public static final String DASH_LEFT = id("dash_left");
    public static final String DOUBLE_JUMP = id("double_jump");
    public static final String DASH_JUMP = id("dash_jump");
    public static final String GLIDE = id("glide");
    public static final String WALL_JUMP_FORWARD = id("wall_jump_forward");
    public static final String WALL_JUMP_BACK = id("wall_jump_back");
    public static final String WALL_JUMP_RIGHT = id("wall_jump_right");
    public static final String WALL_JUMP_LEFT = id("wall_jump_left");
    public static final String HARD_LANDING = id("hard_landing");
    public static final String ROLL_FORWARD = id("roll_forward");
    public static final String ROLL_BACK = id("roll_back");
    public static final String ROLL_RIGHT = id("roll_right");
    public static final String ROLL_LEFT = id("roll_left");
    public static final String SLIDE = id("slide");
    /** Under something that the other one would touch. */
    public static final String SLIDE_LOW = id("slide_low");
    /** Back on the feet after either. */
    public static final String SLIDE_UP = id("slide_up");
    /** Hanging from an edge: a loop. */
    public static final String LEDGE = id("ledge");
    /** From it to the top. */
    public static final String CLIMB_UP = id("climb_up");
    /** Over something low. */
    public static final String VAULT = id("vault");

    /** Ticks a dash clip goes on after the push, while the player brakes. */
    private static final int BRAKING = 6;

    private static final Set<String> LEAPS = Set.of(DOUBLE_JUMP, DASH_JUMP, WALL_JUMP_FORWARD, WALL_JUMP_BACK,
            WALL_JUMP_RIGHT, WALL_JUMP_LEFT);

    private static final Set<String> DASHES = Set.of(DASH_FORWARD, DASH_BACK, DASH_RIGHT, DASH_LEFT);

    private static final Set<String> ROLLS = Set.of(ROLL_FORWARD, ROLL_BACK, ROLL_RIGHT, ROLL_LEFT);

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

    /** The roll of the new core; played at the pace it was drawn for. */
    public static String roll(Heading heading) {
        return switch (heading) {
            case FORWARD -> ROLL_FORWARD;
            case BACK -> ROLL_BACK;
            case LEFT -> ROLL_LEFT;
            case RIGHT -> ROLL_RIGHT;
        };
    }

    /** The clip that, seen in a mirror, goes where this one does: the other way for one that goes sideways. */
    public static String inAMirror(String clip) {
        return clip.endsWith("_left") && isFeet(clip) ? clip.replace("_left", "_right")
                : clip.endsWith("_right") && isFeet(clip) ? clip.replace("_right", "_left") : clip;
    }

    /** Where the push off the wall sends the player: forward, the wall was behind them. */
    public static String wallJump(Heading heading) {
        return switch (heading) {
            case FORWARD -> WALL_JUMP_FORWARD;
            case BACK -> WALL_JUMP_BACK;
            case LEFT -> WALL_JUMP_LEFT;
            case RIGHT -> WALL_JUMP_RIGHT;
        };
    }

    /** A leap that lets the arms alone when they are busy with a blow, and that landing ends. */
    public static boolean isLeap(String clip) {
        return LEAPS.contains(clip);
    }

    public static boolean isDash(String clip) {
        return DASHES.contains(clip);
    }

    public static boolean isRoll(String clip) {
        return ROLLS.contains(clip);
    }

    public static boolean isSlide(String clip) {
        return clip.equals(SLIDE) || clip.equals(SLIDE_LOW);
    }

    public static boolean isHands(String clip) {
        return clip.equals(LEDGE) || clip.equals(CLIMB_UP) || clip.equals(VAULT);
    }

    /** All of them: what the feet do. */
    public static boolean isFeet(String clip) {
        return isLeap(clip) || isDash(clip) || isRoll(clip) || isSlide(clip) || isHands(clip) || clip.equals(SLIDE_UP) || clip.equals(GLIDE) || clip.equals(HARD_LANDING);
    }

    /** Length of a dash clip whose push takes this long. The end of the push is the clip's contact. */
    public static int dashDuration(int dashTicks) {
        return dashTicks + BRAKING;
    }

    private static String id(String name) {
        return DoomForge.MOD_ID + ":" + name;
    }
}
