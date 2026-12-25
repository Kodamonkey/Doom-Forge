package dev.doomforge.mobility.core;

/** Facts about the player that the rules read. */
public enum Flag {
    GROUNDED, IN_FLUID, CLIMBING, RIDING, FLYING, GLIDING, SPECTATOR,
    ELYTRA_EQUIPPED, MAY_FLY,
    /** In a plunge, or getting up from one. */
    MOVEMENT_LOCKED,
    /** In the middle of a hit: wings stay closed. */
    STRIKING
}
