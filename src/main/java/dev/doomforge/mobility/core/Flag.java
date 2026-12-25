package dev.doomforge.mobility.core;

/** Facts about the player that the rules read. */
public enum Flag {
    GROUNDED, IN_FLUID, CLIMBING, RIDING, FLYING, GLIDING, SPECTATOR,
    ELYTRA_EQUIPPED, MAY_FLY,
    /** Nothing sets it until stuns exist. */
    MOVEMENT_LOCKED,
    /** In the middle of a hit: wings stay closed. */
    STRIKING
}
