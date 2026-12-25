package dev.doomforge.grave.core;

/** Where a tombstone goes. */
public enum GravePlace {
    /** Where the player fell, even in the air or under water: it floats there. */
    HERE,
    /** The last firm ground they stood on. */
    LAST_GROUND,
    /** The world's starting point. */
    WORLD_SPAWN;

    /**
     * @param inLava       lava would have to be entered to touch it
     * @param offTheWorld  below the world, or over a column with nothing in it
     * @param groundKnown  they have stood on something since they arrived
     */
    public static GravePlace of(boolean inLava, boolean offTheWorld, boolean groundKnown) {
        if (!inLava && !offTheWorld) {
            return HERE;
        }
        return groundKnown ? LAST_GROUND : WORLD_SPAWN;
    }
}
