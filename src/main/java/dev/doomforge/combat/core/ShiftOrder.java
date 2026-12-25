package dev.doomforge.combat.core;

/** What a press of the sneak key does: the first of five steps that holds. */
public final class ShiftOrder {
    private static final int FIGHT_TICKS = 10;

    private ShiftOrder() {}

    public enum Does {
        /** Lets go of the ledge or the wall. */
        LET_GO,
        /** Folds the wings and falls. */
        DIVE,
        LANDING_ROLL,
        ROLL,
        SLIDE,
        /** What the key does in Minecraft. */
        CROUCH
    }

    /** A photo of the player. As it comes, somebody standing still on the ground. */
    public static final class Facts {
        public boolean onGround = true;
        public boolean hanging;
        public boolean gliding;
        /** High enough for a landing roll. */
        public boolean falling;
        /** Some direction key is down. */
        public boolean moving;
        /** Ticks since a strike or a raised guard of the player's own: 0 while it lasts. */
        public int sinceFight = Integer.MAX_VALUE;
        public boolean sprinting;
        /** Somebody is about to strike the player. */
        public boolean warned;
    }

    public static Does choose(Facts f) {
        if (!f.onGround) {
            return f.hanging ? Does.LET_GO : f.gliding ? Does.DIVE : f.falling ? Does.LANDING_ROLL : Does.CROUCH;
        }
        if (f.moving && f.sinceFight <= FIGHT_TICKS) return Does.ROLL;
        if (f.sprinting) return Does.SLIDE;
        return f.moving && f.warned ? Does.ROLL : Does.CROUCH;
    }
}
