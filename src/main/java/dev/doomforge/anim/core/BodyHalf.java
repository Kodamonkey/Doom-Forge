package dev.doomforge.anim.core;

/**
 * A body plays two things at once: what the feet do and what the hands do. Each half has a clip of its own.
 * It travels by its position: new ones go at the end.
 */
public enum BodyHalf {
    /** Hips and legs: a dash, a roll, a jump, a glide. */
    FEET,
    /** Torso, head and arms: a strike, the guard, a spell. */
    HANDS;

    /** Which one a part of the body belongs to. The other one may still have a say in it: {@link HandsShare}. */
    public static BodyHalf of(Part part) {
        return switch (part) {
            case ROOT, RIGHT_LEG, LEFT_LEG, RIGHT_SHIN, LEFT_SHIN -> FEET;
            case HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_FOREARM, LEFT_FOREARM, RIGHT_ITEM, LEFT_ITEM -> HANDS;
        };
    }
}
