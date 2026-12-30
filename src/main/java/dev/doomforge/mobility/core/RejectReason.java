package dev.doomforge.mobility.core;

/** Why a move request was refused. Payloads encode it by ordinal: never reorder it. */
public enum RejectReason {
    BAD_STATE, ON_GROUND, LOCKED, TOO_SOON, NO_CHARGES, NO_STAMINA,
    /** The player has not learned it. */
    NOT_LEARNED,
    NO_WALL,
    /** The wall of the last wall jump. */
    SAME_WALL,
    /** Nothing to take hold of, or to go over. */
    NO_EDGE,
    /** The edge just left. */
    SAME_EDGE,
    /** One of the {@link SmoothZones}. */
    SMOOTH
}
