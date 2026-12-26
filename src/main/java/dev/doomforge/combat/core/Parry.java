package dev.doomforge.combat.core;

/** How well a blow was parried. */
public enum Parry {
    /** Not at all, or by the rules of before the new core. */
    NONE(1),
    NORMAL(1),
    PERFECT(1.2f);

    private final float posture;

    Parry(float posture) {
        this.posture = posture;
    }

    /** Times the posture that a parry takes. */
    public float posture() { return posture; }
}
