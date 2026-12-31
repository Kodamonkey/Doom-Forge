package dev.doomforge.foe.core;

/** What one enemy knows of one player: from nothing to a fight, and back. Times are game times. */
public final class Awareness {
    public enum State {
        CALM,
        /** It stops and turns; once sure enough, it goes to look. */
        DOUBT,
        /** It breathes in. Killed now, it never shouts. */
        STARTLED,
        FIGHT,
        /** It has lost them. */
        SEARCH
    }

    /** What has just happened in {@link #tick}. */
    public enum News { NONE, STARTLED, SHOUTS, LOST, GIVES_UP }

    public static final double DOUBTS = 30;
    public static final double GOES_TO_LOOK = 60;
    public static final double FULL = 100;
    /** What whoever hears a shout is left at, and the most that any noise does. */
    public static final double HEARD_AT_MOST = 90;
    public static final int BREATH = 14;
    public static final int HARD_BREATH = 8;
    public static final int LOSES_AFTER = 100;
    public static final int SEARCHES = 200;
    /** Of {@link #step}. Below them, from 1 to 5, it doubts or searches; at 0 it knows nothing. */
    public static final int STEP_STARTLED = 6;
    public static final int STEP_FIGHT = 7;
    private static final double BUMP = 25;
    private static final int REMEMBERS = 20;
    private static final double FADES = 0.8;
    private static final int LEAST_TO_SEE = 6;
    private static final double PER_STEP = (FULL - DOUBTS) / 5;

    private final int breath;
    private State state = State.CALM;
    private double value;
    private boolean goes;
    private long since;
    private long sensed;
    /** It got to the fight by itself, through its shout. */
    private boolean shouted;

    /** @param hard it is no common enemy: it needs less to shout */
    public Awareness(boolean hard, long now) {
        breath = hard ? HARD_BREATH : BREATH;
        since = now;
        sensed = now;
    }

    /** Ticks in which it finds out somebody that looks this far away: {@link Bulk#apparent}. */
    public static double ticksToSee(double apparent) { return Math.max(LEAST_TO_SEE, 2 * apparent - 2); }

    public State state() { return state; }

    public double value() { return value; }

    /** When it last saw or heard them. */
    public long sensed() { return sensed; }

    /** It walks to where it noticed them. Once it has set out it goes on until it is calm. */
    public boolean goesToLook() { return state == State.SEARCH || state == State.DOUBT && goes; }

    /** Whether it has found them out, not counting a shout of the last {@code forgiven} ticks. */
    public boolean hasSeen(long now, int forgiven) {
        return state == State.FIGHT && !(shouted && now - since < forgiven);
    }

    /** There is nothing to remember. */
    public boolean empty() { return state == State.CALM && value == 0; }

    /** It has had them in sight for the last {@code ticks}. */
    public void sees(double apparent, int ticks, long now) {
        add(FULL * ticks / ticksToSee(apparent), FULL, now);
    }

    /** @param adds {@link Noise#adds} */
    public void hears(double adds, long now) {
        add(adds, HEARD_AT_MOST, now);
    }

    public void bumped(long now) {
        add(BUMP, FULL, now);
    }

    /** At least this sure from now on. {@link #FULL} startles it. */
    public void suspect(double atLeast, long now) {
        add(atLeast - value, FULL, now);
    }

    private void add(double much, double atMost, long now) {
        sensed = now;
        if (state == State.FIGHT || state == State.STARTLED) {
            return;
        }
        value = Math.max(value, Math.min(atMost, value + much));
        judge(now);
    }

    /** It knows, without a breath or a shout. */
    public void reveal(long now) {
        sensed = now;
        if (state != State.FIGHT) {
            value = FULL;
            shouted = false;
            enter(State.FIGHT, now);
        }
    }

    /** It wants nothing more from them. */
    public void letGo(long now) {
        value = 0;
        goes = false;
        enter(State.CALM, now);
    }

    /** This player has blown ash into its eyes. Whoever fights fights on; the others forget what they saw and go to look. */
    public void blinded(long now) {
        if (state != State.FIGHT) {
            sensed = now;
            dims(GOES_TO_LOOK, now);
        }
    }

    /** Somebody else has. */
    public void forgets(long now) {
        if (state != State.FIGHT) {
            dims(Math.min(value, GOES_TO_LOOK), now);
        }
    }

    private void dims(double to, long now) {
        value = to;
        if (state == State.STARTLED) {
            enter(State.DOUBT, now);
        }
        judge(now);
    }

    /** Whoever it fights is gone from its sight. */
    public void loses(long now) {
        if (state == State.FIGHT) {
            value = GOES_TO_LOOK;
            enter(State.SEARCH, now);
        }
    }

    /** Once per tick. */
    public News tick(long now) {
        switch (state) {
            case STARTLED -> {
                if (now - since >= breath) {
                    sensed = now;
                    shouted = true;
                    enter(State.FIGHT, now);
                    return News.SHOUTS;
                }
            }
            case FIGHT -> {
                if (now - sensed >= LOSES_AFTER) {
                    loses(now);
                    return News.LOST;
                }
            }
            case SEARCH -> {
                if (sure()) {
                    enter(State.STARTLED, now);
                    return News.STARTLED;
                }
                if (now - since >= SEARCHES) {
                    letGo(now);
                    return News.GIVES_UP;
                }
            }
            case CALM, DOUBT -> {
                if (sure()) {
                    enter(State.STARTLED, now);
                    return News.STARTLED;
                }
                if (now - sensed > REMEMBERS) {
                    value = Math.max(0, value - FADES);
                    judge(now);
                }
            }
        }
        return News.NONE;
    }

    /** Thirds do not add up to a whole. */
    private boolean sure() { return value > FULL - 1e-6; }

    private void judge(long now) {
        if (state == State.SEARCH) {
            return;
        }
        State next = value >= DOUBTS ? State.DOUBT : State.CALM;
        goes = next == State.DOUBT && (goes || value >= GOES_TO_LOOK);
        if (next != state) {
            enter(next, now);
        }
    }

    private void enter(State next, long now) {
        state = next;
        since = now;
    }

    /** What its player is told, from 0 to 7. */
    public int step() {
        return switch (state) {
            case CALM -> 0;
            case DOUBT, SEARCH -> 1 + Math.clamp((int) ((value - DOUBTS) / PER_STEP), 0, 4);
            case STARTLED -> STEP_STARTLED;
            case FIGHT -> STEP_FIGHT;
        };
    }
}
