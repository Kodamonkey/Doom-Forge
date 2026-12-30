package dev.doomforge.saga.core;

import java.util.Locale;

/** A place that the saga chose in this world and must find again. Saved by name: new ones go at the end. */
public enum Site {
    FORGE, WALL, BRIDGE;

    /** Its name on the disk. */
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
