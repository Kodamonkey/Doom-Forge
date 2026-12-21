package dev.doomforge.mobility.core;

/**
 * A move the player can request. The double jump is mid-air only; the dash works in the air and on
 * the ground. Payloads encode this enum by ordinal: never reorder it.
 */
public enum MobilityMove { DOUBLE_JUMP, DASH }
