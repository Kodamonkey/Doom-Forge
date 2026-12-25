package dev.doomforge.combat.core;

/** The one strike that a dash, a slide or a roll gives, while it lasts and a little after. */
public final class StrikeWindow {
    /** Longer ago than any window. */
    public static final int NEVER = Integer.MAX_VALUE;

    private boolean open;
    private long end;

    /** The movement begins and will last this long. */
    public void open(long now, int ticks) {
        open = true;
        end = now + ticks;
    }

    /** Its strike came out, or something else (a jump) put an end to it. */
    public void close() { open = false; }

    /** Ticks since the movement ended: 0 while it lasts, {@link #NEVER} without its strike. */
    public int since(long now) { return open ? (int) Math.max(0, now - end) : NEVER; }
}
