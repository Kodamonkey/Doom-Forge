package dev.doomforge.combat.core;

/** Which defence answers when several could stop the same hit. */
public final class DefenseRule {
    private DefenseRule() {}

    public static Defense first(boolean farness, boolean aegis, boolean dash) {
        if (farness) return Defense.FARNESS;
        // Before the dash, so that a hit on the shield is seen and heard even in the middle of one.
        if (aegis) return Defense.AEGIS;
        return dash ? Defense.DASH : Defense.NONE;
    }
}
