package dev.doomforge.candle.core;

/** When the archer of the candle shoots and how far it stays. */
public final class ArcherMind {
    /** Nearer than this it gives ground. */
    private static final double NEAR = 6.5;
    /** Further than this it does not shoot. */
    public static final double FAR = 13;
    /** Within reach of the knife. */
    private static final double KNIFE = 2.6;
    private static final int EVERY = 60;
    private static final int EVERY_UP = 40;
    /** After one cut it makes room before it does anything else. */
    private static final int KNIFE_EVERY = 60;
    /** From too near it also makes room between two arrows, for so much longer. */
    private static final int MAKES_ROOM = 30;

    public enum Step { NEARER, STAY, BACK }

    private long readyAt = Long.MIN_VALUE;
    private long knifeAt = Long.MIN_VALUE;

    /** @param high they stand where they cannot get to it */
    public boolean shoots(double distance, boolean sees, boolean high, long now) {
        return sees && distance > KNIFE && distance <= FAR && now >= readyAt + (distance < NEAR && !high ? MAKES_ROOM : 0);
    }

    /** It has begun to draw. */
    public void shot(long now, boolean high) { readyAt = now + (high ? EVERY_UP : EVERY); }

    public boolean cuts(long now) { return now >= knifeAt; }

    public void cut(long now) {
        knifeAt = now + KNIFE_EVERY;
        readyAt = Math.max(readyAt, knifeAt);
    }

    /** Its sergeant says now. */
    public void ordered() { readyAt = Long.MIN_VALUE; }

    public Step step(double distance, boolean sees) {
        return !sees || distance > FAR ? Step.NEARER : distance < NEAR ? Step.BACK : Step.STAY;
    }
}
