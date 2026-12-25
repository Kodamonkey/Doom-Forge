package dev.doomforge.progress.core;

/** Something that happens only after holding a button down: it fills while held and drains when let go. */
public final class Hold {
    private final int ticks;
    private boolean held;
    private int filled;
    private int before;

    public Hold(int ticks) {
        this.ticks = Math.max(1, ticks);
    }

    public void press() {
        held = true;
    }

    public void release() {
        held = false;
    }

    public boolean held() {
        return held;
    }

    /** True on the tick it is full. It then starts again from empty and has to be pressed again. */
    public boolean tick() {
        before = filled;
        if (!held) {
            filled = Math.max(0, filled - 2);
            return false;
        }
        if (++filled < ticks) {
            return false;
        }
        held = false;
        filled = 0;
        before = 0;
        return true;
    }

    /** From 0 to 1, between the last tick and the next. */
    public float progress(float partialTick) {
        return Math.min(1f, (before + (filled - before) * partialTick) / ticks);
    }
}
