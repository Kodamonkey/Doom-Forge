package dev.doomforge.combat.core;

/**
 * Every strike a weapon may give, by what the body was doing. It travels by its position: new ones go at the end.
 */
public enum Move {
    /** The combo itself. */
    CHAIN(Place.TAKES, false),
    DASH(Place.TAKES, true),
    ROLL(Place.TAKES, true),
    CRITICAL(Place.RESETS, false),
    SLIDE(Place.TAKES, true),
    /** Throws whoever it hits into the air. */
    LAUNCH(Place.TAKES, true),
    AIR(Place.KEEPS, false),
    /** Ends a string in the air, downwards. */
    SLAM(Place.KEEPS, false),
    /** After a parry that did not open the rival. */
    ANSWER(Place.KEEPS, false),
    CHARGED(Place.KEEPS, false),
    /** From a wall or a ledge. */
    WALL(Place.TAKES, false),
    /** Right after jumping off a wall. */
    THROAT(Place.TAKES, false),
    /** On whoever has no posture left. */
    FINISHER(Place.RESETS, false),
    /** On whoever has not noticed the player. */
    SILENT(Place.RESETS, false),
    PLUNGE(Place.KEEPS, false);

    /** What a strike does to the combo on the ground. */
    enum Place {
        /** It is one of its hits. */
        TAKES,
        /** The combo goes on where it was. */
        KEEPS,
        /** What follows is the first hit. */
        RESETS
    }

    private final Place place;
    private final boolean harderThird;

    Move(Place place, boolean harderThird) {
        this.place = place;
        this.harderThird = harderThird;
    }

    Place place() { return place; }

    /** Whether it hits harder when it is the third of the combo. */
    boolean harderThird() { return harderThird; }

    /** A strike of the combo that some movement gives: repeating it wears less. */
    public boolean ofMovement() { return place == Place.TAKES && this != CHAIN; }

    /** Which hit of the combo it sounds and feels like, for one in this place: out of a movement, the first. */
    public int likeHit(int place) { return ofMovement() ? 0 : this == SLAM ? 2 : place; }

    /** It is given in the air, to whoever is above or below too. */
    public boolean ofTheAir() { return this == AIR || this == SLAM; }

    /** Ticks that it leaves a common creature on the floor. */
    public int topples() { return this == SLIDE ? 20 : 0; }

    /** How many blocks further up and down it gets. */
    public double taller() { return ofTheAir() ? AirString.TALLER : 0; }
}
