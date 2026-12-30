package dev.doomforge.saga.core;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Something that a player is doing and that is told as an {@link Act} at its end. One at a time: end the last one first. */
public final class OpenAct {
    private final Set<Integer> whom = new LinkedHashSet<>();
    /** Null while there is none. */
    private Act.Kind kind;
    private long tick;
    private long until;
    private boolean onBeat;
    private boolean useful;
    /** It has reached or stopped something: its tick is known. */
    private boolean counted;

    public void begin(Act.Kind kind, long now, boolean onBeat) {
        whom.clear();
        this.kind = kind;
        tick = now;
        until = now;
        this.onBeat = onBeat;
        useful = false;
        counted = false;
    }

    /** @param rival they fight the player */
    public void reaches(int who, boolean rival, long now) {
        if (kind == null) return;
        whom.add(who);
        count(now);
        useful |= rival;
    }

    /** It keeps something away from the player, whoever sent it. */
    public void serves(long now) {
        if (kind == null) return;
        count(now);
        useful = true;
    }

    private void count(long now) {
        if (!counted) tick = now;
        counted = true;
    }

    /** It was this one all along. */
    public void becomes(Act.Kind other) {
        if (kind != null) kind = other;
    }

    /** Something may still come of it up to this tick. */
    public void waitUntil(long tick) { until = Math.max(until, tick); }

    public boolean isOpen() { return kind != null; }

    public boolean useful() { return kind != null && useful; }

    /** Nothing else can come of it. */
    public boolean due(long now) { return kind != null && now > until; }

    /** What there is to tell, once: null if there is none. */
    public Act end() {
        if (kind == null) return null;
        Act act = new Act(kind, tick, List.copyOf(whom), useful, onBeat);
        kind = null;
        return act;
    }
}
