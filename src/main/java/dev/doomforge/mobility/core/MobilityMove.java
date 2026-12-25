package dev.doomforge.mobility.core;

/**
 * A move the player can request. All but the dash need the air. The glide is the only one that lasts: this
 * asks to open the wings. Payloads encode this enum by ordinal: never reorder it.
 */
public enum MobilityMove { DOUBLE_JUMP, DASH, WALL_JUMP, GLIDE }
