package dev.doomforge.combat.core;

/**
 * On the server: what the last parry of a player still gives them. A strike of its own if it opened nobody, or the one
 * critical if it did, which they may ask for before the news reach them. One per player.
 */
public final class AfterParry {
    /** Instead of when an opening began: that parry left nobody open. */
    public static final long SHUT = Long.MIN_VALUE;
    /** For how long the player may still not know of it: 6 ticks each way, the 12 it lasts, and some to spare. */
    static final int UNHEARD = 30;

    private boolean unspent;
    private int foe;
    private long at;
    private long heardAt;
    private boolean heard;
    private long opening = SHUT;

    /** @param opening when what it opened began, or {@link #SHUT} */
    public void parried(long now, int foe, long opening) {
        unspent = true;
        heard = false;
        at = now;
        this.foe = foe;
        this.opening = opening;
    }

    /** The player's own side says that they know of the parry of then. */
    public void heard(long parriedAt, long now) {
        if (parriedAt != at || heard) return;
        heard = true;
        heardAt = now;
    }

    /** Its strike has come out. */
    public void spend() { unspent = false; }

    /**
     * Ticks since the player knew of it, as {@link StrikeChoice.Facts#sinceParry} wants them: 0 until they do.
     *
     * @param slack ticks in favour of the player
     */
    public int since(long now, int slack) {
        if (!unspent || opened()) return StrikeWindow.NEVER;
        if (!heard) return now - at <= UNHEARD ? 0 : StrikeWindow.NEVER;
        return (int) Math.max(0, now - heardAt - slack);
    }

    /** Whether a click now would still be its answer. */
    public boolean answers(long now, int slack) { return since(now, slack) <= StrikeChoice.ANSWER_TICKS; }

    /** The same once they know: what they have not said yet is not counted. */
    public int sinceKnown(long now) { return heard ? since(now, 0) : StrikeWindow.NEVER; }

    public boolean opened() { return unspent && opening != SHUT; }

    /** When the opening that it made in this one began, or {@link #SHUT}. */
    public long opening(int foe) { return unspent && foe == this.foe ? opening : SHUT; }
}
