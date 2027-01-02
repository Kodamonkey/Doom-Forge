package dev.doomforge.lesson.core;

/**
 * The strip of the right moment: where the window is, and where a press falls. In ticks: of a parry, from the blow; of the
 * beat, from the start of the strike before.
 *
 * @param bestFrom from here on it is not only in time, but just in time. After {@code to} if there is no such thing
 */
public record Strip(int first, int from, int bestFrom, int to, int last) {
    private static final int EARLY = 10;
    private static final int LATE = 6;

    /** @param ticks that a guard parries for, and for how many of the last ones it is a just one */
    public static Strip parry(int ticks, int just) { return new Strip(-ticks - EARLY, -ticks, -just, 0, LATE); }

    public static Strip beat(int from, int link) { return new Strip(Math.min(0, from - LATE), from, link + 1, link, link + LATE); }

    public boolean good(int tick) { return tick >= from && tick <= to; }

    public boolean best(int tick) { return good(tick) && tick >= bestFrom; }

    /** From 0 at the left end to 1 at the other. */
    public float along(double tick) { return (float) Math.clamp((tick - first) / (last - first), 0, 1); }
}
