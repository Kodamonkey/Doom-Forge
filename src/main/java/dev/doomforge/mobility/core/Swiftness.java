package dev.doomforge.mobility.core;

/** How much faster than in Minecraft a player walks and runs, and what that must not change. */
public final class Swiftness {
    /** The share that is added to the speed of the feet: a player runs at 6.7 blocks per second instead of 5.6. */
    public static final double BONUS = 0.2;

    private Swiftness() {}

    /**
     * Minecraft widens the view with the speed, by half of it: right for a sprint or a potion, but not for a speed that
     * is always there, nor should it narrow for somebody held in place.
     *
     * @param view    how much Minecraft widens it
     * @param speed   the speed that it went by
     * @param free    the same if nothing held the player in place
     * @param bonus   the share of it that comes from here
     * @param walking the speed that leaves the view alone
     */
    public static double view(double view, double speed, double free, double bonus, double walking) {
        return view * (free / (1 + bonus) / walking + 1) / (speed / walking + 1);
    }
}
