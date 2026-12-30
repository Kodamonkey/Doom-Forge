package dev.doomforge.folk.core;

/** What somebody's body is doing. Travels by its number: new ones go at the end. */
public enum Gesture {
    STAND(0),
    // At work.
    HAMMER(40), INSPECT(60), SMOKE(70), PACK(100), STRAPS(50), LOOK_FAR(80), EAT(90),
    // When something happens.
    POINT(0), WARY(0),
    // In a scene, besides those above.
    SIT(0), GIVE_HAND(0), TURN_BACK(0);

    private final int ticks;

    Gesture(int ticks) { this.ticks = ticks; }

    /** How long it lasts before it begins again; 0, it is held. */
    public int ticks() { return ticks; }

    /** Whatever cannot be read is standing. */
    public static Gesture of(int number) {
        return number >= 0 && number < values().length ? values()[number] : STAND;
    }
}
