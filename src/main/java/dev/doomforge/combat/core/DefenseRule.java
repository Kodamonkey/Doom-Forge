package dev.doomforge.combat.core;

/** Which defence answers when several could stop the same hit. */
public final class DefenseRule {
    private DefenseRule() {}

    public static Defense first(boolean farness, boolean aegis, boolean dash, boolean parry, boolean guard) {
        if (farness) return Defense.FARNESS;
        // Before the dash, so that a hit on the shield is seen and heard even in the middle of one.
        if (aegis) return Defense.AEGIS;
        if (dash) return Defense.DASH;
        // The guard is what is left of a press that came too early.
        if (parry) return Defense.PARRY;
        return guard ? Defense.GUARD : Defense.NONE;
    }
}
