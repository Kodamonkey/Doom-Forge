package dev.doomforge.foe.core;

import java.util.HashMap;
import java.util.Map;

/**
 * The openings that somebody staggered leaves, as the server keeps them. Each one is worth one critical, for whoever
 * asks for it first, and is told from the others by when it began. Not thread-safe, one for each creature.
 */
public final class Opening {
    /**
     * For how long after its end it can still be asked for. The player sees it up to 6 ticks late and 2 longer than it
     * lasts, and their request takes up to 6 more.
     */
    static final int LATE_TICKS = 14;

    /** When each one ends, by when it began: whoever is far away may still be looking at the one before. */
    private final Map<Long, Long> ends = new HashMap<>();

    /** @param until when the stagger ends */
    public void open(long now, long until) {
        ends.values().removeIf(end -> now >= end + LATE_TICKS);
        ends.put(now, until);
    }

    /** That one has been used. */
    public void close(long since) { ends.remove(since); }

    public boolean grants(long since, long now) {
        Long end = ends.get(since);
        return end != null && now < end + LATE_TICKS;
    }
}
