package dev.doomforge.mobility.core;

/** The numbers of a roll. Its speeds are {@link Push#ROLL}. */
public final class Roll {
    public static final int TICKS = Push.ROLL.size();
    /** The body is this long curled up under the blades. */
    public static final int LOW_TICKS = 4;
    /** And this tall, in blocks, as in a slide. */
    public static final float LOW_HEIGHT = 0.6f;
    /** The same as a dash. Any cheaper, and rolling and striking without looking beats a rival. */
    static final float COST = 1.5f;
    /** From the start of one to the start of the next. */
    static final int WAIT_TICKS = 10;

    private Roll() {}
}
