package dev.doomforge.combat.core.twinblades;

import dev.doomforge.combat.core.ComboState;
import java.util.ArrayList;
import java.util.List;

/** The form in progress. Not thread-safe; one instance per player and per side. */
public final class FormRun {
    /** Stands for the end of the form where one of its cuts is named by its number. */
    public static final int END = -1;

    private boolean active;
    private Form form;
    private long start;
    /** Ticks that this side goes behind the player's own. */
    private int behind;
    private int seq;
    /** The first cut that has not come yet. */
    private int next;
    /** The form before that one, and when it was over or would have been. */
    private int previousSeq;
    private long previousEnd;
    private int begun;
    /** It was {@link #cutShort}, with this much left of it, and its last cuts are landing. */
    private boolean landing;
    private int leftWhenCut;
    /** It was {@link #cutShort} long before the blow of its crossing, which still lands in its own time. */
    private boolean owes;

    /** One of its cuts, from 0, or {@link #END}. */
    public record Step(int contact) {
        public boolean ended() { return contact == END; }
    }

    /** @param seq the press that asked for it, so that a refusal can name it */
    public void start(long now, Form form, int seq) {
        previousSeq = this.seq;
        previousEnd = this.form == null ? now : end();
        this.form = form;
        this.seq = seq;
        start = now;
        behind = 0;
        next = 0;
        active = true;
        landing = false;
        owes = false;
        begun++;
    }

    /**
     * The same for the server, which goes one tick behind whoever goes through an enemy: they tell where they are at the
     * end of each tick. The form lasts as long as on their own side all the same, and what is left of it counts from there.
     */
    public void startBehind(long now, Form form, int seq) {
        start(now + 1, form, seq);
        behind = 1;
    }

    public boolean active() { return active; }

    /** The one in progress, or the last one; null before the first. */
    public Form form() { return form; }

    public long startedAt() { return start; }

    public int seq() { return seq; }

    /** How many have begun on this side. Unlike the numbers of the presses, nobody else chooses it. */
    public int begun() { return begun; }

    /** A cut that lands now is of this form: it is in progress, or it was {@link #cutShort} and nobody has called {@link #stop} yet. */
    public boolean lands() { return active || landing; }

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
     * lands, and nobody cuts the crossing before its blow. Until {@link #stop} it is still what is thrown back if one of
     * them is, and {@link #left} says what was left of it.
     *
     * <p>If more than {@code slack} is missing until that blow, it waits for its tick: {@link #owed} gives it. Our own
     * client never cuts a crossing, so this is one that lies, or news that all came at once.
     *
     * @param early ticks that the news may come before its time
     */
    public List<Step> cutShort(long now, int early, int slack) {
        if (!active) return List.of();
        leftWhenCut = left(now);
        if (now + slack < start + FormSpec.of(form).crossing()) {
            owes = true;
            active = false;
            return List.of();
        }
        landing = true;
        List<Step> steps = tick(Math.max(now + early, start + FormSpec.of(form).crossing()));
        active = false;
        return steps.stream().filter(step -> !step.ended()).toList();
    }

    /** There is a blow to come of a form that is over, unless {@link #stop} forgives it. */
    public boolean owes() { return owes; }

    /** That blow, on its tick. Until {@link #stop} it is of this form, as those of {@link #cutShort}. */
    public List<Step> owed(long now) {
        if (!owes || now - start < FormSpec.of(form).crossing()) return List.of();
        owes = false;
        landing = true;
        leftWhenCut = (int) Math.max(0, end() - now);
        return List.of(new Step(next++));
    }

    /** Ticks until its end, by the count of the player's own side; 0 if there is none. */
    public int left(long now) { return active ? (int) Math.max(0, end() - now) : landing ? leftWhenCut : 0; }

    /** The form that {@code seq} asked for is this one or the one before, so {@link #endOf} knows it. */
    public boolean knows(int seq) { return seq != ComboState.NO_PRESS && (seq == this.seq || seq == previousSeq); }

    /** When that one was over, or would have been if nothing had cut it. */
    public long endOf(int seq) { return seq == this.seq ? end() : previousEnd; }

    private long end() { return start - behind + FormSpec.of(form).duration(); }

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
    public void stop() {
        active = false;
        landing = false;
        owes = false;
    }
}
