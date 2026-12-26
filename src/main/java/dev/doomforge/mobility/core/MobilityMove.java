package dev.doomforge.mobility.core;

/**
 * A move the player can request. All but the dash and the roll need the air. The glide is the only one that lasts: this
 * asks to open the wings. The plunge ends on the ground, and nothing else starts before that. Payloads encode
 * this enum by ordinal: never reorder it.
 */
public enum MobilityMove { DOUBLE_JUMP, DASH, WALL_JUMP, GLIDE, PLUNGE, ROLL }
