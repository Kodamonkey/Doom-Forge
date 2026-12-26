package dev.doomforge.combat.core.wawi;

import java.util.ArrayList;
import java.util.List;

/** The form in progress. Not thread-safe; one instance per player and per side. */
public final class FormRun {
    /** Stands for the end of the form where one of its cuts is named by its number. */
    public static final int END = -1;

    private boolean active;
    private Form form;
    private long start;
    private int seq;
    /** The first cut that has not come yet. */
    private int next;

    /** One of its cuts, from 0, or {@link #END}. */
    public record Step(int contact) {
        public boolean ended() { return contact == END; }
    }

    /** @param seq the press that asked for it, so that a refusal can name it */
    public void start(long now, Form form, int seq) {
        this.form = form;
        this.seq = seq;
        start = now;
        next = 0;
        active = true;
    }

    public boolean active() { return active; }

    /** The one in progress, or the last one; null before the first. */
    public Form form() { return form; }

    public long startedAt() { return start; }

    public int seq() { return seq; }

    /** Advances to {@code now}. Returns, in order, everything that happened since the previous call. */
    public List<Step> tick(long now) {
        List<Step> steps = new ArrayList<>();
        if (!active) return steps;
        FormSpec spec = FormSpec.of(form);
        while (next < spec.contacts().size() && now - start >= spec.contacts().get(next).tick()) {
            steps.add(new Step(next++));
        }
        if (now - start >= spec.duration()) {
            active = false;
            steps.add(new Step(END));
        }
        return steps;
    }

    /** Nothing hurts the player on this tick. */
    public boolean untouchable(long now) { return active && now - start < FormSpec.of(form).crossing(); }

    /**
     * Whether a dash, or a new press of the guard, may cut it on this tick: always but on the very tick of a cut, and
     * while the player goes through the enemy.
     */
    public boolean canCut(long now) {
        FormSpec spec = FormSpec.of(form);
        long tick = now - start;
        return tick >= spec.crossing() && spec.contacts().stream().noneMatch(c -> c.tick() == tick);
    }

    /** The first tick from {@code now} on which it may be cut: what is asked for before waits until then. */
    public long cutsFrom(long now) {
        long at = now;
        while (!canCut(at)) {
            at++;
        }
        return at;
    }

    /** Cuts it if it can be cut now. True if it was. What it cost does not come back. */
    public boolean cut(long now) {
        if (!active || !canCut(now)) return false;
        active = false;
        return true;
    }

    /** Whatever the tick: the player was parried, stunned or killed, or changed weapon. */
    public void stop() { active = false; }
}
