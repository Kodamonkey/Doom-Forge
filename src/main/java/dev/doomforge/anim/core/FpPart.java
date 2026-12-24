package dev.doomforge.anim.core;

/**
 * What a clip can move in the first-person view. The fingers belong to the hand that makes the gesture:
 * their x angle is how far they curl (0 straight, 90 a fist) and their z angle how far they spread.
 */
public enum FpPart {
    RIGHT_ARM("right_arm"),
    LEFT_ARM("left_arm"),
    ITEM("item"),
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
