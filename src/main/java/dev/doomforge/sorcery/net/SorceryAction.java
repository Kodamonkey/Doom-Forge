package dev.doomforge.sorcery.net;

/** What a sorcery request asks for. Sent by ordinal: only ever append values. */
public enum SorceryAction {
    START_CHARGE, CAST, CANCEL_CHARGE,
    /** A bolt let go during a strike, which leaves with the edge and does not cut it. */
    CAST_ON_EDGE
}
