package dev.doomforge.combat.core;

/** Hits that connected in a row. Full, it is worth a critical. */
public final class StreakState {
    private int hits;
    private long lastAt;

    public int hits() { return hits; }

    public boolean charged(CriticalTuning t) { return hits >= t.streakHits(); }

    /** A hit of the combo reached a rival. */
    public void connect(long now, CriticalTuning t) {
        hits = Math.min(t.streakHits(), hits + 1);
        lastAt = now;
    }

    /** All of it at once: a parry. */
    public void charge(long now, CriticalTuning t) {
        hits = t.streakHits();
        lastAt = now;
    }

    public void lose() { hits = 0; }

    /** What there is lasts as long from now as if it had just come. */
    public void keep(long now) { lastAt = Math.max(lastAt, now); }

    /** A critical that was never given leaves them as they were. */
    public void giveBack(int spent, long now) {
        hits = Math.max(hits, spent);
        keep(now);
    }

    /** Forgets it after too long without connecting. */
    public void tick(long now, CriticalTuning t) {
        if (now - lastAt > t.streakTicks()) lose();
    }
}
