package dev.doomforge.anim.core;

/**
 * Player model parts a clip can move, seen from outside. {@link #ROOT} turns and moves the whole player about
 * the hips; {@link #BODY} turns the torso about the waist and carries the arms. Both take the head along without
 * turning it, since it looks where the player does, and both always add. Forearms and shins turn about the elbow
 * and the knee, on top of their limb, and what each hand holds turns about the fist, on top of its forearm.
 */
public enum Part {
    ROOT("root", Mode.ADD),
    HEAD("head", Mode.ADD),
    BODY("body", Mode.ADD),
    RIGHT_ARM("right_arm", Mode.SET),
    LEFT_ARM("left_arm", Mode.SET),
    RIGHT_FOREARM("right_forearm", Mode.SET),
    LEFT_FOREARM("left_forearm", Mode.SET),
    RIGHT_LEG("right_leg", Mode.SET),
    LEFT_LEG("left_leg", Mode.SET),
    RIGHT_SHIN("right_shin", Mode.SET),
    LEFT_SHIN("left_shin", Mode.SET),
    RIGHT_ITEM("right_item", Mode.ADD),
    LEFT_ITEM("left_item", Mode.ADD);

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
            case RIGHT_FOREARM -> LEFT_FOREARM;
            case LEFT_FOREARM -> RIGHT_FOREARM;
            case RIGHT_LEG -> LEFT_LEG;
            case LEFT_LEG -> RIGHT_LEG;
            case RIGHT_SHIN -> LEFT_SHIN;
            case LEFT_SHIN -> RIGHT_SHIN;
            case RIGHT_ITEM -> LEFT_ITEM;
            case LEFT_ITEM -> RIGHT_ITEM;
            case ROOT, HEAD, BODY -> this;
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
