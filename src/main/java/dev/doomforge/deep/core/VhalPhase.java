package dev.doomforge.deep.core;

/** The three fights in one. */
public enum VhalPhase {
    /** Slow and huge, with the hammer. */
    HAMMER(2 / 3.0),
    /** The channels of the hall run with metal and his blows leave fire. */
    LIT_FORGE(1 / 3.0),
    /** The unfinished blade. */
    LAST_BLADE(0);

    /** Share of his health at which it ends. */
    private final double until;

    VhalPhase(double until) { this.until = until; }

    public double until() { return until; }
}
