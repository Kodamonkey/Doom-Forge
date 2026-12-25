package dev.doomforge.mobility.core;

/** Remembers a key pressed a moment too early, so that the move comes out as soon as it can. */
public final class PressBuffer {
    private final int ticks;
    private int left;

    public PressBuffer(int ticks) {
        this.ticks = ticks;
    }

    /** Once per tick, before {@link #waiting}. */
    public void tick(boolean pressed) {
        if (pressed) {
            left = ticks;
        } else if (left > 0) {
            left--;
        }
    }

    public boolean waiting() {
        return left > 0;
    }

    public void clear() {
        left = 0;
    }
}
