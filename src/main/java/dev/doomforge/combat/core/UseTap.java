package dev.doomforge.combat.core;

/** The use button pressed on a neighbour: letting go at once talks to them, and holding it is the guard. */
public final class UseTap {
    private static final int NOTHING = -1;

    private int held = NOTHING;
    private int whom;

    public enum Becomes { WAITS, TALK, GUARD }

    public void begin(int whom) {
        this.whom = whom;
        held = 0;
    }

    /** It is not known yet what it is. */
    public boolean waiting() { return held != NOTHING; }

    /** Whom it was pressed on. */
    public int whom() { return whom; }

    /** Once per tick while it waits. */
    public Becomes tick(boolean down) {
        if (down && ++held < UseOrder.TAP_TICKS) {
            return Becomes.WAITS;
        }
        held = NOTHING;
        return down ? Becomes.GUARD : Becomes.TALK;
    }

    public void forget() { held = NOTHING; }
}
