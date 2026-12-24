package dev.doomforge.combat.core;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The combo state machine. Not thread-safe; one instance per player and per side. */
public final class ComboState {
    /** Flags that refuse a press outright; {@link ComboFlag#DASHING} only delays it. */
    private static final Set<ComboFlag> BLOCKING = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE,
            ComboFlag.USING_ITEM, ComboFlag.CHARGING_BOLT, ComboFlag.LOCKED);

    private final List<ComboEvent> pending = new ArrayList<>();
    private boolean active;
    private boolean impactDone;
    private int hitIndex;
    private long hitStart;
    private int activeSeq;
    private boolean buffered;
    private int bufferedSeq;
    private int nextHit;
    private long lastEnd;

    public ComboState() {}

    public boolean active() { return active; }

    /** The hit in progress, or the last one that started; from 0. */
    public int hitIndex() { return hitIndex; }

    /** Game time at which the current (or last) hit started. */
    public long hitStart() { return hitStart; }

    /** The press that started the current (or last) hit. */
    public int activeSeq() { return activeSeq; }

    /** True if a press is waiting for its turn. */
    public boolean buffered() { return buffered; }

    /** An attack press. During a hit or a dash it is kept, one at most; it never shortens the hit. */
    public PressResult press(long now, int seq, Set<ComboFlag> flags, ComboTuning t, boolean server) {
        if (blocked(flags, t)) return PressResult.IGNORED;
        if (active || flags.contains(ComboFlag.DASHING)) {
            if (buffered) return PressResult.IGNORED;
            buffered = true;
            bufferedSeq = seq;
            return PressResult.BUFFERED;
        }
        start(now, seq, t, server);
        return PressResult.STARTED;
    }

    /** Advances to {@code now}. Returns, in order, everything that happened since the previous call. */
    public List<ComboEvent> tick(long now, Set<ComboFlag> flags, ComboTuning t, boolean server) {
        if (active && (!t.enabled() || flags.contains(ComboFlag.NO_WEAPON) || flags.contains(ComboFlag.BAD_STATE))) {
            cancel();
        }
        if (active) {
            impactIfDue(now, t);
            if (now - hitStart >= t.hit(hitIndex).durationTicks()) end(now, t);
        }
        if (!active && buffered && !flags.contains(ComboFlag.DASHING)) {
            buffered = false;
            if (!blocked(flags, t)) {
                start(now, bufferedSeq, t, server);
                impactIfDue(now, t);
            }
        }
        List<ComboEvent> events = List.copyOf(pending);
        pending.clear();
        return events;
    }

    /** Stops the current hit, if any, drops the kept press and sends the combo back to its first hit. */
    public void cancel() {
        if (active) emit(ComboEvent.Type.CANCELLED);
        active = false;
        buffered = false;
        nextHit = 0;
    }

    /**
     * Cancels only what the press {@code seq} caused. True if that was the hit in progress; a press
     * that was still waiting is dropped without touching the hit, and any other number does nothing.
     */
    public boolean cancelSeq(int seq) {
        if (active && activeSeq == seq) {
            cancel();
            return true;
        }
        if (buffered && bufferedSeq == seq) buffered = false;
        return false;
    }

    private static boolean blocked(Set<ComboFlag> flags, ComboTuning t) {
        return !t.enabled() || flags.stream().anyMatch(BLOCKING::contains);
    }

    private void start(long now, int seq, ComboTuning t, boolean server) {
        hitIndex = now - lastEnd <= t.chainWindow(server) ? nextHit % t.hitCount() : 0;
        hitStart = now;
        activeSeq = seq;
        active = true;
        impactDone = false;
        emit(ComboEvent.Type.STARTED);
    }

    private void impactIfDue(long now, ComboTuning t) {
        if (impactDone || now - hitStart < t.hit(hitIndex).impactTick()) return;
        impactDone = true;
        emit(ComboEvent.Type.IMPACT);
    }

    private void end(long now, ComboTuning t) {
        emit(ComboEvent.Type.ENDED);
        active = false;
        lastEnd = now;
        nextHit = (hitIndex + 1) % t.hitCount();
    }

    private void emit(ComboEvent.Type type) { pending.add(new ComboEvent(type, hitIndex, activeSeq)); }
}
