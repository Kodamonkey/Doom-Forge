package dev.doomforge.combat.core;

/**
 * The streak that a critical or a storm of cuts has taken, on the player's own side. Until the server says that it is
 * gone it still looks full, and it is worth only one of them.
 */
public final class SpentStreak {
    /** For how long the server is waited for: 6 ticks each way, and some to spare. */
    static final int LONGEST = 16;

    private int last;
    private int lastSeq;
    private long until = Long.MIN_VALUE;

    /** @param seq the number of the critical or of the form */
    public void spend(long now, int seq) {
        if (last == 0) return;
        lastSeq = seq;
        until = now + LONGEST;
    }

    /**
     * Whether it is worth a critical. Asked every tick, or it could miss that the streak has gone.
     *
     * @param shown the hits that the server last told of
     */
    public boolean full(int shown, int needed, long now) {
        if (shown < last) until = Long.MIN_VALUE;
        last = shown;
        return shown >= needed && now >= until;
    }

    /** The server did not let that one out, so it has taken nothing. */
    public void refused(int seq) {
        if (seq == lastSeq) until = Long.MIN_VALUE;
    }
}
