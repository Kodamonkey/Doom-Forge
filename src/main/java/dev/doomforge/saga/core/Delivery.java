package dev.doomforge.saga.core;

/** The saga is built in seven deliveries. What belongs to a later one has its name already, but nobody can have it. */
public final class Delivery {
    /** The one that this version of the mod carries. Raise it when the next one can be played whole. */
    public static final int NOW = 1;

    private Delivery() {
    }
}
