package dev.doomforge.anim.core;

/** What a clip can move in the first-person view. */
public enum FpPart {
    RIGHT_ARM("right_arm"),
    LEFT_ARM("left_arm"),
    ITEM("item");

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
