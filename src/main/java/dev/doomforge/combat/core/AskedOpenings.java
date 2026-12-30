package dev.doomforge.combat.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The openings that a player has already asked a critical for, on their own side. Until the server says that they are
 * closed they still look open, and each one is worth one critical.
 */
public final class AskedOpenings {
    /** More than anybody fights at once. Those of the dead would stay otherwise: nobody comes back with their number. */
    static final int MOST = 32;
    /** Instead of when it was told of: the player's own side has only guessed it. */
    public static final long GUESSED = Long.MIN_VALUE;

    /** The oldest first. */
    private final Map<Integer, Long> asked = new LinkedHashMap<>();
    private int lastSeq;
    private int lastFoe;

    /**
     * @param foe    id of whoever is open
     * @param toldAt what tells this opening of theirs from the next one: when the server told of it
     * @param seq    the number of the critical
     */
    public void ask(int foe, long toldAt, int seq) {
        asked.remove(foe);
        asked.put(foe, toldAt);
        if (asked.size() > MOST) asked.remove(asked.keySet().iterator().next());
        lastSeq = seq;
        lastFoe = foe;
    }

    public boolean has(int foe, long toldAt) {
        Long one = asked.get(foe);
        if (one != null && one == GUESSED) {
            asked.put(foe, toldAt);
            return true;
        }
        return one != null && one == toldAt;
    }

    /** Another parry begins: whatever was guessed before and never seen takes nothing from it. */
    public void forgetGuesses() { asked.values().removeIf(at -> at == GUESSED); }

    /** The server did not give that critical, so its opening may still be there. */
    public void refused(int seq) {
        if (seq == lastSeq) asked.remove(lastFoe);
    }
}
