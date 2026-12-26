package dev.doomforge.combat.core.twinblades;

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

    /** The player is going through the enemy, or on the very tick of the blow at the end of it. */
    public boolean crosses(long now) { return active && FormSpec.of(form).crossing() > 0 && now - start <= FormSpec.of(form).crossing(); }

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

    /**
     * For the server, which hears of it a little late: the player has cut it already. Whatever they saw land by then
     * lands, and nobody cuts the crossing before its blow.
     *
     * @param early ticks that the news may come before its time
     */
    public List<Step> cutShort(long now, int early) {
        if (!active) return List.of();
        List<Step> steps = tick(Math.max(now + early, start + FormSpec.of(form).crossing()));
        active = false;
        return steps.stream().filter(step -> !step.ended()).toList();
    }

    /** Ticks until its end; 0 if there is none. */
    public int left(long now) { return active ? (int) Math.max(0, start + FormSpec.of(form).duration() - now) : 0; }

    /** Whether this little of it is left, or nothing: what the player's own side has begun after it may take its place. */
    public boolean nearlyOver(long now, int early) { return left(now) <= early; }

    /** Whether a guard throws back the cut that has just come: the last one. The small ones of a storm go on. */
    public boolean bounces() { return next == FormSpec.of(form).contacts().size(); }

    /** Cuts it if it can be cut now. True if it was. What it cost does not come back. */
    public boolean cut(long now) {
        if (!active || !canCut(now)) return false;
        active = false;
        return true;
    }

    /** Whatever the tick: the player was parried, stunned or killed, or changed weapon. */
    public void stop() { active = false; }
}
