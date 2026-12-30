package dev.doomforge.mobility.core;

/**
 * A move the player can request. All but the dash, the roll and the slide need the air. The glide is the only one that lasts: this
 * asks to open the wings. The plunge ends on the ground, and nothing else starts before that. Payloads encode
 * this enum by ordinal: never reorder it.
 */
public enum MobilityMove {
    DOUBLE_JUMP, DASH, WALL_JUMP, GLIDE, PLUNGE, ROLL, SLIDE;

    /** The stance it leaves the player in, with the new core. */
    public Stance stance() {
        return switch (this) {
            case GLIDE -> Stance.GLIDE;
            case PLUNGE -> Stance.PLUNGE;
            case ROLL -> Stance.ROLL;
            case SLIDE -> Stance.SLIDE;
            case DOUBLE_JUMP, DASH, WALL_JUMP -> Stance.NONE;
        };
    }

    /** One of those that everybody knows and that start with both feet on the floor. */
    public boolean onlyOnGround() { return this == ROLL || this == SLIDE; }
}
