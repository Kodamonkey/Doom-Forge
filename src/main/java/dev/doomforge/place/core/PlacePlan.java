package dev.doomforge.place.core;

/**
 * A drawing: a place, or a part of one that stands by itself, as it is when nobody has touched it. The ground of the
 * held days is made from it and put right by it. The same question always has the same answer, on any thread.
 */
public interface PlacePlan {
    PlaceId place();

    /** Everything that is drawn is in here. */
    Box bounds();

    /** The block of the dimension at that point; {@link Part#AIR} where nothing is drawn. */
    Part at(int x, int y, int z);

    /** Somebody there is on its floor or in the air over it. */
    boolean holds(double x, double y, double z);
}
