package dev.doomforge.combat.core;

import java.util.HashMap;
import java.util.Map;

/**
 * The openings that a player has already asked a critical for, on their own side. Until the server says that they are
 * closed they still look open, and each one is worth one critical.
 */
public final class AskedOpenings {
    private final Map<Integer, Long> asked = new HashMap<>();
    private int lastSeq;
    private int lastFoe;

    /**
     * @param foe    id of whoever is open
     * @param toldAt what tells this opening of theirs from the next one: when the server told of it
     * @param seq    the number of the critical
     */
    public void ask(int foe, long toldAt, int seq) {
        asked.put(foe, toldAt);
        lastSeq = seq;
        lastFoe = foe;
    }

    public boolean has(int foe, long toldAt) { return Long.valueOf(toldAt).equals(asked.get(foe)); }

    /** The server did not give that critical, so its opening may still be there. */
    public void refused(int seq) {
        if (seq == lastSeq) asked.remove(lastFoe);
    }
}
