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

    /** Forgets it after too long without connecting. */
    public void tick(long now, CriticalTuning t) {
        if (now - lastAt > t.streakTicks()) lose();
    }
}
