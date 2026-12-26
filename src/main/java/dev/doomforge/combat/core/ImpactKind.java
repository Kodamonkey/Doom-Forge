package dev.doomforge.combat.core;

/** How a blow that lands is felt: how long the drawing of each body is held, in ticks, and how far the view nods. */
public enum ImpactKind {
    LIGHT(0.5f, 1, 0.3f),
    /** The first two hits of a sword, and those out of a dash and out of a roll. */
    CUT(1, 1.5f, 0.3f),
    FINISHER(1.5f, 2, 0.8f),
    HEAVY(2, 3, 0.8f),
    PARRY(2, 2, -0.6f),
    CRITICAL(3, 4, 1.5f);

    private static final int LAST_HIT = 2;

    private final float striker;
    private final float struck;
    private final float degrees;

    ImpactKind(float striker, float struck, float degrees) {
        this.striker = striker;
        this.struck = struck;
        this.degrees = degrees;
    }

    /** The one of a hit of the combo, from 0, or of {@link ComboState#CRITICAL}. */
    public static ImpactKind of(WeaponKind weapon, int hit) {
        if (hit == ComboState.CRITICAL) return CRITICAL;
        return switch (weapon) {
            case LIGHT -> LIGHT;
            case HEAVY -> HEAVY;
            case NORMAL -> hit == LAST_HIT ? FINISHER : CUT;
        };
    }

    public float striker() { return striker; }

    public float struck() { return struck; }

    /** Down, or up if below 0. */
    public float degrees() { return degrees; }
}
