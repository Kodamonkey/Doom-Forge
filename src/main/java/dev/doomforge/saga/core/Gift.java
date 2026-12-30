package dev.doomforge.saga.core;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * What the saga teaches a player. A gift costs no embers and is not lost when the tree is melted down. It is not an
 * {@code Ability}: those are counted to know that the tree is whole. Saved by name and lent by position: new ones go at
 * the end, and none is ever renamed.
 */
public enum Gift {
    /** Hanging from edges and going over low walls. */
    LOOSE_BODY(1),
    /** Killing whoever has not seen them, and leaping to the next. */
    SILENT_STRIKE(1),
    /** Holding the breath and blowing. */
    BREATH(1),
    /** The end of somebody whose posture is broken. */
    BREAK(1),
    WALL_RUN(2),
    /** Stepping on an enemy. */
    FOOTHOLD(2),
    /** Kneeling before the ash of whoever fell. */
    FAREWELL(2),
    /** A deadly blow leaves them on their knees. */
    EMBER_HEART(3),
    /** Calling a friend into the combo. */
    CALL(3),
    NECK_LEAP(3),
    /** Stepping on whoever sweeps their feet. */
    FOOTHOLD_SWEEP(3),
    /** A cut that hits nobody stays in the air. */
    HUNG_CUT(4),
    /** A perfect step leaves a figure of ash behind. */
    MOULT(4),
    /** What Farness holds flies where they aim. */
    OPEN_FARNESS(4),
    EMBER_CHAIN(5),
    /** Parrying for whoever is behind. */
    COVER(5),
    WHITE_HEAT(5),
    /** The critical of whoever they said farewell to. */
    LEARNT_BLOW(6);

    private final int delivery;

    Gift(int delivery) {
        this.delivery = delivery;
    }

    /** The first delivery in which it can be had. */
    public int delivery() { return delivery; }

    public boolean built() { return delivery <= Delivery.NOW; }

    public static Set<Gift> allBuilt() {
        Set<Gift> built = EnumSet.noneOf(Gift.class);
        for (Gift gift : values()) {
            if (gift.built()) built.add(gift);
        }
        return Collections.unmodifiableSet(built);
    }

    /** For its words and its setting. */
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
