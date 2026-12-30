package dev.doomforge.mobility.core;

/**
 * A move the player can request. All but the dash, the roll and the slide need the air. The glide is the only one that lasts: this
 * asks to open the wings. The plunge ends on the ground, and nothing else starts before that. The last four are for
 * whoever has the gift of the loose body: {@link LedgeRules}. Payloads encode this enum by ordinal: never reorder it.
 */
public enum MobilityMove {
    DOUBLE_JUMP, DASH, WALL_JUMP, GLIDE, PLUNGE, ROLL, SLIDE,
    /** Taking hold of an edge. */
    LEDGE,
    /** From it to the top. */
    CLIMB_UP,
    /** Off it, away from the wall. */
    LEDGE_JUMP,
    VAULT;

    /** The stance it leaves the player in, with the new core. */
    public Stance stance() {
        return switch (this) {
            case GLIDE -> Stance.GLIDE;
            case PLUNGE -> Stance.PLUNGE;
            case ROLL -> Stance.ROLL;
            case SLIDE -> Stance.SLIDE;
            case LEDGE -> Stance.LEDGE;
            case CLIMB_UP -> Stance.CLIMB_UP;
            case VAULT -> Stance.VAULT;
            case DOUBLE_JUMP, DASH, WALL_JUMP, LEDGE_JUMP -> Stance.NONE;
        };
    }

    /** One of those that everybody knows and that start with both feet on the floor. */
    public boolean onlyOnGround() { return this == ROLL || this == SLIDE; }

    /** One of those that {@link LedgeRules} decides. */
    public boolean ofTheHands() { return this == LEDGE || this == CLIMB_UP || this == LEDGE_JUMP || this == VAULT; }
}
