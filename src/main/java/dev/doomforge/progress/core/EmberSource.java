package dev.doomforge.progress.core;

/** Where embers, the points of the tree, come from (first version design, 7.1): what each is worth and how many times. */
public enum EmberSource {
    FORGE(1, 6), HEART(1, 6), KNIGHT(1, 3), ARCANIST(1, 3), OREN(4, 1), YSRA(4, 1), GORM(4, 1),
    /** The last smith. Whoever had beaten him before he gave any gets them on joining. */
    VHAL(9, 1);

    private final int embers;
    private final int times;

    EmberSource(int embers, int times) {
        this.embers = embers;
        this.times = times;
    }

    /** What it gives each time that it still gives any. */
    public int embers() { return embers; }

    /** How many times it does, for one player. */
    public int times() { return times; }
}
