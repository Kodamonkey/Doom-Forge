package dev.doomforge.combat.core;

/**
 * Tells on the server when a press was made that its player dates by their own clock, so that a connection that stumbles
 * does not move it. What it answers is when the press would have been heard had it come like the others.
 */
public final class SharedClock {
    /** A press may have been made this much before what the delay explains. */
    private static final int MARGIN = 2;

    /** The clock of the server when something happens, less the player's when they see it. */
    private final LastFew apart = new LastFew();

    /** The player's clock said {@code told} when they were asked something at {@code asked}. */
    public void heard(long told, long asked) { apart.add(asked - told); }

    /**
     * What the player saw when they pressed had happened {@code delay} ticks before the answer. That moment has to be
     * between {@code now - delay - } {@link #MARGIN} and {@code now}. If not, it counts from when it is heard.
     *
     * @param told  by the player's clock. They may say anything
     * @param delay what is waited for them, and not what this press took: the blow is judged by the same measure
     * @param over  what their connection takes besides, which nobody waits for
     */
    public long pressed(long told, long now, int delay, int over) {
        if (apart.isEmpty()) return now;
        long made = told + apart.middle() + delay + over;
        return made >= now - MARGIN && made <= now + delay ? made : now;
    }
}
