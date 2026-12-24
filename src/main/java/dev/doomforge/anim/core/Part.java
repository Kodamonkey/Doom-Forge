package dev.doomforge.anim.core;

/** Player model parts a clip can move, seen from outside. */
public enum Part {
    HEAD("head", Mode.ADD),
    BODY("body", Mode.ADD),
    RIGHT_ARM("right_arm", Mode.SET),
    LEFT_ARM("left_arm", Mode.SET);

    private final String jsonName;
    private final Mode defaultMode;

    Part(String jsonName, Mode defaultMode) {
        this.jsonName = jsonName;
        this.defaultMode = defaultMode;
    }

    public String jsonName() { return jsonName; }

    public Mode defaultMode() { return defaultMode; }

    /** The same part on the other side of the body, for left-handed players. */
    public Part mirror() {
        return switch (this) {
            case RIGHT_ARM -> LEFT_ARM;
            case LEFT_ARM -> RIGHT_ARM;
            case HEAD, BODY -> this;
        };
    }

    /** The part with this file name, or null. */
    public static Part byJsonName(String name) {
        for (Part p : values()) {
            if (p.jsonName.equals(name)) return p;
        }
        return null;
    }
}
