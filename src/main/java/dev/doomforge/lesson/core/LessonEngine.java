package dev.doomforge.lesson.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import javax.annotation.Nullable;

/** Gives a {@link LessonPlan}: what comes next, and how it helps whoever does not manage. The same for all of them. */
public final class LessonEngine {
    /** Every so many failures in a step it is shown again. From the first time on, each one says why. */
    private static final int SHOWS = 3;
    /** With so many it is made easier, without a word. Never the window of a parry: it would be no use outside. */
    private static final int HELPS = 6;
    private static final int PUTS_OFF = 10;
    private static final int MORE_WARNING = 6;

    /** What has changed for whoever gives the lesson. */
    public enum News {
        NOTHING, CLOSER, FAILED,
        /** A failure after which it has to be shown again. */
        SHOW,
        /** The one that is enough for today. */
        PUT_OFF,
        /** On to the next step. */
        STEP,
        DONE
    }

    private final LessonPlan plan;
    private final List<Integer> rows;
    private final List<Cause> causes = new ArrayList<>();
    private int at;
    private Trial trial;
    private int failures;
    private boolean over;
    private boolean done;

    /**
     * @param from the row of its table where they left it. If it is not there, from the start
     * @param has  what the saga already has
     */
    public LessonEngine(LessonPlan plan, int from, Predicate<Need> has) {
        this.plan = plan;
        rows = plan.open(has);
        at = Math.max(0, rows.indexOf(from));
        trial = step().goal().trial();
    }

    public LessonPlan plan() { return plan; }

    public LessonStep step() { return plan.steps().get(row()); }

    /** Its place in the table: what is saved. */
    public int row() { return rows.get(at); }

    /** For whoever reads it, from 1. */
    public int number() { return at + 1; }

    public int of() { return rows.size(); }

    public int failures() { return failures; }

    public List<Mark> marks() { return trial.marks(); }

    /** Nothing else can happen in it. */
    public boolean over() { return over; }

    public boolean done() { return done; }

    /** Ticks that the blow of this step warns now. */
    public int warning() { return step().warning() + (failures >= HELPS ? MORE_WARNING : 0); }

    /** Blocks of the hole of this step now. */
    public int gap() { return Math.max(0, step().gap() - (failures >= HELPS ? 1 : 0)); }

    /** What to say of the last failure, if anything. */
    @Nullable
    public Cause cause() {
        if (failures < SHOWS) return null;
        return failures % SHOWS == 0 ? usual(causes.subList(causes.size() - SHOWS, causes.size())) : causes.getLast();
    }

    /** The one that comes the most times; of two alike, the last. */
    @Nullable
    static Cause usual(List<Cause> causes) {
        Map<Cause, Integer> times = new EnumMap<>(Cause.class);
        causes.stream().filter(Objects::nonNull).forEach(cause -> times.merge(cause, 1, Integer::sum));
        Cause usual = null;
        for (Cause cause : causes) {
            if (cause != null && (usual == null || times.get(cause) >= times.get(usual))) usual = cause;
        }
        return usual;
    }

    public News see(Sign sign, long now) {
        if (over) return News.NOTHING;
        Outcome outcome = trial.see(sign, now);
        return switch (outcome.kind()) {
            case NOTHING -> News.NOTHING;
            case CLOSER -> News.CLOSER;
            case FAILED -> fail(outcome.cause());
            case MET -> next();
        };
    }

    private News fail(@Nullable Cause cause) {
        causes.add(cause);
        failures++;
        over = failures >= PUTS_OFF;
        return over ? News.PUT_OFF : failures % SHOWS == 0 ? News.SHOW : News.FAILED;
    }

    private News next() {
        if (at + 1 == rows.size()) {
            over = done = true;
            return News.DONE;
        }
        at++;
        failures = 0;
        causes.clear();
        trial = step().goal().trial();
        return News.STEP;
    }

    /** The attempt starts over: something got in the middle. */
    public void again() { trial.again(); }
}
