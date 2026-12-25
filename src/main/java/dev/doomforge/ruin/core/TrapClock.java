package dev.doomforge.ruin.core;

/** What an ember trap goes through, one look at a time, on the server. */
public final class TrapClock {
    public enum Phase {
        /** Waiting for somebody. */
        ARMED,
        /** Smoke: it is seen where they will come out. */
        RISING,
        /** Its guardian is out. Only for a trap that keeps one. */
        OUT,
        /** Nothing will ever come out again. */
        SPENT
    }

    /** What has to be done in the world this tick. */
    public enum Event { NONE, MARK, RELEASE, REARM }

    /** What is known of the guardian that came out. */
    public enum Guard { THERE, GONE, DEAD }

    /** Time to see the smoke and step back. */
    public static final int RISE_TICKS = 24;
    /** A guardian may take some ticks to load after its trap, or be on its way back. */
    public static final int GONE_TICKS = 100;

    private final boolean keeper;
    private Phase phase;
    private int timer;

    /** @param keeper whether it holds a guardian, and so arms itself again until that one dies */
    public TrapClock(boolean keeper) {
        this(keeper, Phase.ARMED);
    }

    /** As it was saved. Whoever was still rising waits again. */
    public TrapClock(boolean keeper, Phase phase) {
        this.keeper = keeper;
        this.phase = phase == Phase.RISING || phase == Phase.OUT && !keeper ? Phase.ARMED : phase;
    }

    /**
     * @param seen     somebody who can be fought is close and sees it
     * @param peaceful no monsters now: it does nothing and stays as it is
     * @param near     somebody is still around the place
     */
    public Event tick(boolean seen, boolean peaceful, Guard guard, boolean near) {
        return switch (phase) {
            case ARMED -> {
                if (!seen || peaceful) {
                    yield Event.NONE;
                }
                phase = Phase.RISING;
                timer = RISE_TICKS;
                yield Event.MARK;
            }
            case RISING -> {
                if (peaceful) {
                    phase = Phase.ARMED;
                    yield Event.REARM;
                }
                if (--timer > 0) {
                    yield Event.NONE;
                }
                phase = keeper ? Phase.OUT : Phase.SPENT;
                timer = 0;
                yield Event.RELEASE;
            }
            case OUT -> {
                if (guard == Guard.DEAD) {
                    phase = Phase.SPENT;
                    yield Event.NONE;
                }
                timer = guard == Guard.THERE || near ? 0 : timer + 1;
                if (timer < GONE_TICKS) {
                    yield Event.NONE;
                }
                phase = Phase.ARMED;
                yield Event.REARM;
            }
            case SPENT -> Event.NONE;
        };
    }

    public void spend() {
        phase = Phase.SPENT;
    }

    public Phase phase() {
        return phase;
    }
}
