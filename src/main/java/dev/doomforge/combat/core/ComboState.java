package dev.doomforge.combat.core;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The combo state machine. Not thread-safe; one instance per player and per side. */
public final class ComboState {
    /** Stands for the critical wherever a hit of the combo is named by its number. What follows it is the first hit. */
    public static final int CRITICAL = -1;
    /** Stands for no press at all where one is named by its number. */
    public static final int NO_PRESS = 0;
    /** Flags that refuse a press outright; {@link ComboFlag#DASHING} only delays it. */
    private static final Set<ComboFlag> BLOCKING = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE,
            ComboFlag.USING_ITEM, ComboFlag.HOLDING_SPELL, ComboFlag.LOCKED);

    private final List<ComboEvent> pending = new ArrayList<>();
    private boolean active;
    private boolean impactDone;
    private int hitIndex;
    /** The hit in progress keeps the numbers it started with, whatever is in the hand now. */
    private HitSpec hit;
    private long hitStart;
    private int activeSeq;
    /** The hit before that one: the press that started it and when it was over, or would have been. */
    private int previousSeq;
    private long previousEnd;
    private boolean buffered;
    private int bufferedSeq;
    private boolean bufferedStartOver;
    private int nextHit;
    private long lastEnd;
    /** End of a hit that was cut short by losing the weapon; until then no other hit starts. */
    private long recoverUntil = Long.MIN_VALUE;
    /** A critical waiting for the current hit to end, or null. It goes before a kept press. */
    private HitSpec critical;
    private int criticalSeq;

    public ComboState() {}

    public boolean active() { return active; }

    /** The numbers of the hit in progress, or of the last one that started; null before the first. */
    public HitSpec hit() { return hit; }

    /** The hit in progress, or the last one that started; from 0, or {@link #CRITICAL}. */
    public int hitIndex() { return hitIndex; }

    /** Game time at which the current (or last) hit started. */
    public long hitStart() { return hitStart; }

    /** The press that started the current (or last) hit. */
    public int activeSeq() { return activeSeq; }

    /** True if a press is waiting for its turn. */
    public boolean buffered() { return buffered; }

    /**
     * After an accepted press: true if it leads to the first hit of the combo. The client sends this
     * with the press, because the server's longer chain window could otherwise continue a combo that
     * the client started over.
     */
    public boolean startsOver() {
        if (!active) return nextHit == 0;
        return !buffered && hitIndex == 0;
    }

    /** A press whose place in the combo is decided here, by the chain window. */
    public PressResult press(long now, int seq, Set<ComboFlag> flags, ComboTuning t, boolean server) {
        return press(now, seq, false, flags, t, server);
    }

    /**
     * An attack press. During a hit or a dash it is kept, one at most; it never shortens the hit.
     *
     * @param startOver true to go to the first hit even if the chain window is still open
     */
    public PressResult press(long now, int seq, boolean startOver, Set<ComboFlag> flags, ComboTuning t,
            boolean server) {
        if (blocked(flags, t)) return PressResult.IGNORED;
        if (active || now < recoverUntil || flags.contains(ComboFlag.DASHING)) {
            if (buffered) return PressResult.IGNORED;
            buffered = true;
            bufferedSeq = seq;
            bufferedStartOver = startOver;
            return PressResult.BUFFERED;
        }
        start(now, seq, startOver, t, server);
        return PressResult.STARTED;
    }

    /**
     * Asks for a critical as soon as the hit in progress ends, or takes the request back with null. The kept
     * press is given up when it starts. Whether it is deserved and paid for is up to the caller.
     */
    public void requestCritical(HitSpec spec, int seq) {
        critical = spec;
        criticalSeq = seq;
    }

    /** Advances to {@code now}. Returns, in order, everything that happened since the previous call. */
    public List<ComboEvent> tick(long now, Set<ComboFlag> flags, ComboTuning t, boolean server) {
        // Starting to hold a spell cuts the hit too, but not its recovery: it can be given up for free.
        if (active && (!t.enabled() || flags.contains(ComboFlag.NO_WEAPON) || flags.contains(ComboFlag.BAD_STATE)
                || flags.contains(ComboFlag.HOLDING_SPELL))) {
            loseWeapon();
        }
        if (active) {
            impactIfDue(now);
            if (now - hitStart >= hit.durationTicks()) end(now, t);
        }
        if (!active && critical != null && now >= recoverUntil && !flags.contains(ComboFlag.DASHING)) {
            if (buffered) emitDropped();
            buffered = false;
            startCritical(now, flags, t);
        }
        if (!active && buffered && now >= recoverUntil && !flags.contains(ComboFlag.DASHING)) {
            buffered = false;
            if (!blocked(flags, t)) {
                start(now, bufferedSeq, bufferedStartOver, t, server);
                impactIfDue(now);
            } else {
                emitDropped();
            }
        }
        List<ComboEvent> events = List.copyOf(pending);
        pending.clear();
        return events;
    }

    /**
     * Stops the current hit, if any, drops the kept press and sends the combo back to its first hit.
     * The next hit may start at once: this is how a dash or a spell cuts the recovery.
     */
    public void cancel() {
        if (active) emit(ComboEvent.Type.CANCELLED);
        active = false;
        if (buffered) emitDropped();
        buffered = false;
        if (critical != null) emit(ComboEvent.Type.DROPPED, CRITICAL, criticalSeq);
        critical = null;
        nextHit = 0;
        recoverUntil = Long.MIN_VALUE;
    }

    /**
     * Someone stopped the hit in progress: it ends now, the next one is the first of the combo and has to wait
     * for what was left of this one and {@code extraTicks} more. What was already asked for is dropped. The hit
     * itself gives no event: the caller knows, and shows it.
     */
    public void interrupt(long now, int extraTicks) {
        stopAt(active ? hitStart + hit.durationTicks() : now, extraTicks);
    }

    /**
     * The same, told late, about the hit that the press {@code seq} started. Whatever has started meanwhile is cut
     * too, but the wait counts from the end of the hit that was stopped, as it does for whoever stopped it.
     */
    public void interrupt(long now, int extraTicks, int seq) {
        if (seq != NO_PRESS && seq == activeSeq) {
            stopAt(hitStart + hit.durationTicks(), extraTicks);
        } else if (seq != NO_PRESS && seq == previousSeq) {
            stopAt(previousEnd, extraTicks);
        } else {
            interrupt(now, extraTicks);
        }
    }

    private void stopAt(long end, int extraTicks) {
        long until = recoverUntil;
        active = false;
        cancel();
        recoverUntil = Math.max(until, end + extraTicks);
    }

    /** The guard goes up: it cuts the hit in progress like {@link #loseWeapon}, and what was asked for before it. */
    public void giveWay() {
        if (active || buffered || critical != null) loseWeapon();
    }

    /**
     * The weapon is gone, or one of another kind is in the hand: like {@link #cancel}, but no other hit
     * starts until this one would have ended, so that changing weapons does not skip the recovery.
     */
    public void loseWeapon() {
        long until = active ? hitStart + hit.durationTicks() : recoverUntil;
        cancel();
        recoverUntil = until;
    }

    /**
     * Cancels only what the press {@code seq} caused. True if that was the hit in progress; a press
     * that was still waiting is dropped without touching the hit, and any other number does nothing.
     */
    public boolean cancelSeq(int seq) {
        if (active && activeSeq == seq) {
            boolean laterPress = buffered;
            buffered = false;
            cancel();
            buffered = laterPress;
            return true;
        }
        if (buffered && bufferedSeq == seq) buffered = false;
        if (critical != null && criticalSeq == seq) critical = null;
        return false;
    }

    private static boolean blocked(Set<ComboFlag> flags, ComboTuning t) {
        return !t.enabled() || flags.stream().anyMatch(BLOCKING::contains);
    }

    private void start(long now, int seq, boolean startOver, ComboTuning t, boolean server) {
        hitIndex = !startOver && now - lastEnd <= t.chainWindow(server) ? nextHit % t.hitCount() : 0;
        begin(now, seq, t.hit(hitIndex));
    }

    private void startCritical(long now, Set<ComboFlag> flags, ComboTuning t) {
        HitSpec spec = critical;
        critical = null;
        if (blocked(flags, t)) {
            emit(ComboEvent.Type.DROPPED, CRITICAL, criticalSeq);
            return;
        }
        hitIndex = CRITICAL;
        begin(now, criticalSeq, spec);
    }

    private void begin(long now, int seq, HitSpec spec) {
        previousSeq = activeSeq;
        previousEnd = hit == null ? now : hitStart + hit.durationTicks();
        hit = spec;
        hitStart = now;
        activeSeq = seq;
        active = true;
        impactDone = false;
        emit(ComboEvent.Type.STARTED);
    }

    private void impactIfDue(long now) {
        if (impactDone || now - hitStart < hit.impactTick()) return;
        impactDone = true;
        emit(ComboEvent.Type.IMPACT);
    }

    private void end(long now, ComboTuning t) {
        emit(ComboEvent.Type.ENDED);
        active = false;
        lastEnd = now;
        nextHit = (hitIndex + 1) % t.hitCount();
    }

    private void emitDropped() { emit(ComboEvent.Type.DROPPED, hitIndex, bufferedSeq); }

    private void emit(ComboEvent.Type type) { emit(type, hitIndex, activeSeq); }

    private void emit(ComboEvent.Type type, int hitNumber, int seq) { pending.add(new ComboEvent(type, hitNumber, seq)); }
}
