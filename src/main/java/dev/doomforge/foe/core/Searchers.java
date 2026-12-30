package dev.doomforge.foe.core;

import java.util.HashMap;
import java.util.Map;

/** Who goes around looking for a player they have lost: two at most, and the others look from where they are. */
public final class Searchers {
    private static final int AT_MOST = 2;
    /** Ticks for which a place is kept for whoever does not ask again. */
    static final int KEEPS = 5;

    private final Map<Integer, Long> asked = new HashMap<>();

    /** Asked on every tick. */
    public boolean join(int id, long now) {
        asked.values().removeIf(at -> now - at > KEEPS || at > now);
        if (!asked.containsKey(id) && asked.size() >= AT_MOST) {
            return false;
        }
        asked.put(id, now);
        return true;
    }
}
