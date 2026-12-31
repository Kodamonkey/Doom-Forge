package dev.doomforge.rival.core;

/**
 * The numbers of Clavo that somebody may change.
 *
 * @param damage of any of his blows in Normal
 */
public record ClavoTuning(RivalBody body, float damage) {
    public static ClavoTuning defaults() {
        return new ClavoTuning(new RivalBody(100, 10, 4, 4.8), 4);
    }
}
