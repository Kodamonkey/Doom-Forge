package dev.doomforge.mobility.core;

/** The numbers of getting up from a plunge, with the new core. The rest are a row of the matrix of cuts. */
public final class PlungeLanding {
    /** As long as it lasts unless the settings say otherwise. */
    static final int TICKS = 12;
    /** The strike and the jump of whoever asks for them after the tick of the matrix. */
    public static final int LATE = 8;
    /** The same two moments for a heavy weapon. */
    public static final int HEAVY = 8;
    public static final int HEAVY_LATE = 12;
    /** From one early strike to the next. Without it the whole landing has to pass. */
    public static final int RECHARGE = 60;
    /** What is left of the steps until it ends. */
    public static final float WALK = 0.3f;

    private PlungeLanding() {}
}
