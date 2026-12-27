package dev.doomforge.rival.core;

/** When a rival fights and when it does not. Asked once a tick; what it answers is what its body does. */
public final class Moods {
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** A path can end this far from where it was asked for, and no other brings it nearer. */
    private static final double PATHS_END = 2.25;
    /** Whoever comes back within this time needs no other look. */
    private static final int REMEMBERS_TICKS = 200;

    /**
     * @param stare       ticks it looks at whoever it meets before it fights
     * @param unreachable ticks without a way to its opponent until it gives up on them for now
     * @param leash       blocks it goes after them before it lets them go
     * @param home        blocks from its place at which it is back
     */
    public record Tuning(int stare, int unreachable, double leash, double home) {
        public Tuning(int stare, int unreachable, double leash) { this(stare, unreachable, leash, PATHS_END); }

        public static Tuning defaults() { return new Tuning(30, 100, 24); }
    }

    /**
     * @param target   there is somebody to fight
     * @param reaches  it could hurt them: there is a way, or a line for its spells
     * @param shielded they hold Farness
     * @param fromHome blocks to its place, or 0 if it has none
     * @param strayed  blocks its opponent has drawn it away; see {@link Tether}
     * @param keeps    with nobody to fight it goes back to its place
     */
    public record Facts(boolean target, boolean reaches, boolean shielded, double fromHome, double strayed, boolean keeps) {}

    private Mood mood = Mood.IDLE;
    private long since = NEVER;
    private long reachedAt = NEVER;
    private long foughtAt = NEVER;

    public Mood mood() { return mood; }

    /** Ticks in this mood. */
    public int age(long now) { return (int) Math.min(now - since, 10_000); }

    public Mood update(long now, Facts f, Tuning t) {
        turn(next(now, f, t), now);
        if (mood == Mood.FIGHTING || mood == Mood.HIDING || mood == Mood.BESIEGING) foughtAt = now;
        return mood;
    }

    private Mood next(long now, Facts f, Tuning t) {
        if (mood == Mood.RETURNING && f.fromHome() > t.home()) return mood;
        if (f.strayed() > t.leash()) return Mood.RETURNING;
        if (!f.target()) return f.keeps() && f.fromHome() > t.home() ? Mood.RETURNING : Mood.IDLE;
        if (mood == Mood.IDLE || mood == Mood.RETURNING) {
            reachedAt = now;
            return now - foughtAt <= REMEMBERS_TICKS ? Mood.FIGHTING : Mood.STARING;
        }
        if (f.reaches() || f.shielded()) reachedAt = now;
        if (mood == Mood.STARING && now - since < t.stare()) return mood;
        if (f.shielded()) return Mood.BESIEGING;
        return now - reachedAt >= t.unreachable() ? Mood.HIDING : Mood.FIGHTING;
    }

    /** Somebody has struck it: enough looking. */
    public void provoked(long now) {
        if (mood == Mood.STARING) turn(Mood.FIGHTING, now);
    }

    /** As if it had never met anybody. */
    public void forget() {
        mood = Mood.IDLE;
        since = NEVER;
        foughtAt = NEVER;
    }

    private void turn(Mood to, long now) {
        if (mood != to) {
            mood = to;
            since = now;
        }
    }
}
