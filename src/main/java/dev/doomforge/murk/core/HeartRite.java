package dev.doomforge.murk.core;

/** What a heart of the fog goes through: asleep, its waves, open. One tick at a time, on the server. */
public final class HeartRite {
    public enum Phase { SEALED, RISING, FIGHT, OPEN }

    /** What has to be done in the world this tick. */
    public enum Event { NONE, MARK, SPAWN, OPEN, SLEEP }

    /** Ticks between seeing where they come out and having them there. */
    public static final int RISE_TICKS = 30;
    /** With nobody around for this long it goes back to sleep. */
    public static final int LEFT_ALONE_TICKS = 200;

    private final int waves;
    private Phase phase;
    private int wave;
    private int timer;
    private int alone;

    public HeartRite(int waves) {
        this(waves, Phase.SEALED, 0);
    }

    /** As it was saved. A wave that was still rising rises again. */
    public HeartRite(int waves, Phase phase, int wave) {
        this.waves = waves;
        this.phase = phase;
        this.wave = Math.max(0, Math.min(waves - 1, wave));
        this.timer = RISE_TICKS;
    }

    /**
     * @param close  somebody is close enough to wake it up
     * @param around somebody is still near the fight
     * @param alive  how many of the wave are left; only read during a fight
     */
    public Event tick(boolean close, boolean around, int alive) {
        if (phase == Phase.OPEN) {
            return Event.NONE;
        }
        if (phase == Phase.SEALED) {
            return close ? rise(0) : Event.NONE;
        }
        alone = around ? 0 : alone + 1;
        if (alone >= LEFT_ALONE_TICKS) {
            return abandon();
        }
        if (phase == Phase.RISING) {
            if (--timer > 0) {
                return Event.NONE;
            }
            phase = Phase.FIGHT;
            return Event.SPAWN;
        }
        if (alive > 0) {
            return Event.NONE;
        }
        if (wave + 1 < waves) {
            return rise(wave + 1);
        }
        phase = Phase.OPEN;
        return Event.OPEN;
    }

    /** Nobody can win this fight any more: back to sleep, and next time from the first wave. */
    public Event abandon() {
        if (phase == Phase.SEALED || phase == Phase.OPEN) {
            return Event.NONE;
        }
        phase = Phase.SEALED;
        wave = 0;
        return Event.SLEEP;
    }

    /** Some of the wave are missing without having been killed: all of it comes out again. */
    public Event again() {
        return phase == Phase.FIGHT ? rise(wave) : Event.NONE;
    }

    private Event rise(int next) {
        phase = Phase.RISING;
        wave = next;
        timer = RISE_TICKS;
        alone = 0;
        return Event.MARK;
    }

    public Phase phase() {
        return phase;
    }

    /** From 0. */
    public int wave() {
        return wave;
    }

    public int waves() {
        return waves;
    }
}
