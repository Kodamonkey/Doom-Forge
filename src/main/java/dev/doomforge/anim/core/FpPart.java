package dev.doomforge.anim.core;

/**
 * What a clip can move in the first-person view, drawn for the right hand.
 *
 * <p>In a gesture (a clip with fingers) {@link #RIGHT_ARM} is the arm that makes it: its offset moves the
 * wrist and its angles turn the forearm about it. With all angles at 0 the hand points up with its back to
 * the viewer: x leans the fingers towards the viewer, y turns it (180 shows the palm), z leans it to the
 * left. {@link #WRIST} bends the hand on the forearm in the same way. {@link #LEFT_ARM}, if there, brings up
 * the other hand too, with the same fingers; it is written as if it were a right hand and seen in a mirror.
 *
 * <p>In a clip without fingers, {@link #LEFT_ARM} and {@link #LEFT_ITEM} are what the second of two blades does, also
 * written as if it were a right hand. Without them it does the same as the first one.
 *
 * <p>Fingers use two angles: x is how far they curl, the same in both phalanges (0 straight, 90 a fist),
 * and z how far they spread away from the middle of the hand (below 0 they press together). Fingers that a
 * clip leaves out rest half open.
 */
public enum FpPart {
    RIGHT_ARM("right_arm"),
    LEFT_ARM("left_arm"),
    ITEM("item"),
    LEFT_ITEM("left_item"),
    WRIST("wrist"),
    THUMB("thumb"),
    INDEX("index"),
    MIDDLE("middle"),
    RING("ring"),
    PINKY("pinky");

    private final String jsonName;

    FpPart(String jsonName) { this.jsonName = jsonName; }

    public String jsonName() { return jsonName; }

    /** The part with this file name, or null. */
    public static FpPart byJsonName(String name) {
        for (FpPart p : values()) {
            if (p.jsonName.equals(name)) return p;
        }
        return null;
    }
}
