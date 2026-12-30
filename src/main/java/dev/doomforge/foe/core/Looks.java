package dev.doomforge.foe.core;

import java.util.LinkedHashSet;
import java.util.Set;

/** So many looks through the world in each tick. Whoever is left without one goes before everybody else in the next. */
public final class Looks<T> {
    /** Whoever has begun to look may go a little over it. */
    public static final int PER_TICK = 40;

    private final Set<T> waiting = new LinkedHashSet<>();
    private int traced;

    /** A new tick. */
    public void begin() { traced = 0; }

    /** Whoever has waited longest, if there is still a look for it; or null. Asked before anybody asks {@link #may}. */
    public T next() {
        if (traced >= PER_TICK || waiting.isEmpty()) return null;
        T first = waiting.iterator().next();
        waiting.remove(first);
        return first;
    }

    /** Whether it may look now. If not, it is one of those that wait. */
    public boolean may(T who) {
        if (traced < PER_TICK && waiting.isEmpty()) return true;
        waiting.add(who);
        return false;
    }

    /** One look has been spent. */
    public void traced() { traced++; }

    public void clear() { waiting.clear(); }
}
