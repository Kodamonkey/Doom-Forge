package dev.doomforge.rival.core;

/**
 * When a rival comes to a player by itself. Hardly anything else appears by day on the surface, so a low weight among
 * the monsters would not make them rare: this does.
 *
 * @param gap    ticks between two that come to the same player, at least
 * @param chance of coming, each time it is asked once those have passed
 */
public record SpawnRule(long gap, double chance) {
    /** Ticks between two questions about the same player. */
    public static final int EVERY = 400;
    public static final long NEVER = -1;

    public static SpawnRule defaults() { return new SpawnRule(20 * 60 * 20, 0.04); }

    /** What the place is like. */
    public record Place(boolean allowedBiome, int blockLight, boolean village, boolean sheltered, boolean anotherNear) {}

    /**
     * @param last when one came last, or {@link #NEVER}: whoever is new in the world has the whole gap ahead
     */
    public boolean due(long now, long last, float luck) {
        return last != NEVER && now - last >= gap && luck < chance;
    }

    /** Never next to a torch, in a village, in a place that is safe or with another one around. */
    public static boolean fits(Place p) {
        return p.allowedBiome() && p.blockLight() == 0 && !p.village() && !p.sheltered() && !p.anotherNear();
    }
}
