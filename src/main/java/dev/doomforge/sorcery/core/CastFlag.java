package dev.doomforge.sorcery.core;

/** Facts about the caster that block casting. */
public enum CastFlag {
    BAD_STATE,
    /** Nothing sets it until stuns exist. */
    LOCKED,
    USING_ITEM,
    /** The spell is still to be learnt in the tree. */
    NOT_LEARNED
}
