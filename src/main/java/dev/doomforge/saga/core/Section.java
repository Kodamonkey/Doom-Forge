package dev.doomforge.saga.core;

import java.util.Locale;

/**
 * The parts of a player's record. Each is read by itself, so that one that is missing or damaged takes no other with it.
 * Whoever needs a new part adds it at the end.
 */
public enum Section {
    STORY, GIFTS, LESSONS,
    /** The neighbours, and how each gets on with this player. */
    FOLK,
    /** The last deaths, for the book that keeps them. */
    DEATHS,
    /** The guide ember, the last fire, the forge they left from, the pools seen and the marks. */
    TRAVEL;

    /** Its name on the disk. */
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
