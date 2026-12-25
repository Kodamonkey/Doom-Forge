package dev.doomforge.murk.core;

/** How far one sees in the fog. */
public final class Haze {
    /** Everything up to here is as clear as outside: a warning has to be read. */
    public static final float CLEAR = 12;
    /** Past this, nothing. At 32 blocks a shape is still there. */
    public static final float BLIND = 40;
    /** After the ending: it is there to be looked at. */
    public static final float GOLDEN_CLEAR = 28;
    public static final float GOLDEN_BLIND = 120;
    /** From nothing to everything. */
    private static final float TRANSITION_TICKS = 40;

    private Haze() {
    }

    /** What the eye sees follows where the head is, but takes its time. */
    public static float approach(float shown, float target) {
        float step = 1 / TRANSITION_TICKS;
        return shown < target ? Math.min(target, shown + step) : Math.max(target, shown - step);
    }

    /**
     * A distance of the game's own fog on its way to one of ours. By proportion: going from 200 blocks to
     * 40 in equal steps would show nothing at first and everything at the end. Never longer than it was.
     */
    public static float distance(float own, float thick, float shown) {
        if (own <= thick) {
            return own;
        }
        return (float) (own * Math.pow(thick / own, shown));
    }
}
