package dev.doomforge.mobility.core;

/**
 * The roll out of a fall: the sneak key just before the ground. It is not kept, for the moment is all there is to it. One
 * per player and per side, with the clock of that side.
 */
public final class Tumble {
    /** Only the first press of all these ticks counts. */
    private static final int EVERY = 12;
    private static final int PERFECT_TICKS = 2;
    private static final int TICKS = 5;
    private static final long LONG_AGO = Long.MIN_VALUE / 2;
    public static final float STAMINA = 2;

    /** What it leaves of the damage of the fall. */
    public enum Kind {
        NONE(1), ROLLED(0.5f), PERFECT(0.2f);

        private final float damage;

        Kind(float damage) { this.damage = damage; }

        public float damage() { return damage; }
    }

    private long pressedAt = LONG_AGO;
    /** On the server: when the press was by the first that was told of it, and the last that was told. */
    private long firstAt = LONG_AGO;
    private int toldAgo;
    private boolean used;

    /** The key goes down in the air. False if it comes too soon after another. */
    public boolean press(long now) {
        if (now - pressedAt < EVERY) return false;
        pressedAt = now;
        used = false;
        return true;
    }

    /**
     * On the server: the player's own side says on every tick how long ago the press was. For the same press that only
     * grows, however long the connection stops in between.
     *
     * @param slack ticks that the message may take more or less than the others
     */
    public boolean told(long now, int ago, int slack) {
        if (ago < 0 || ago > TICKS) return false;
        long at = now - ago;
        if (at - firstAt >= EVERY - slack) {
            firstAt = at;
            used = false;
        } else if (ago <= toldAgo) {
            return false;
        }
        toldAgo = ago;
        pressedAt = at;
        return true;
    }

    /** How long ago the press was, if it would still be worth something now, or -1. */
    public int ago(long now) { return used || now - pressedAt > TICKS ? -1 : (int) (now - pressedAt); }

    /** What touching the ground now gives. */
    public Kind at(long now) {
        int ago = ago(now);
        return ago < 0 ? Kind.NONE : ago <= PERFECT_TICKS ? Kind.PERFECT : Kind.ROLLED;
    }

    /** It has given its roll. */
    public void used() { used = true; }
}
