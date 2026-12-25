package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.WeaponKind;

/** One player's combo on one side, with what was last seen of the things that cut it short. */
public final class CombatData {
    public final ComboState combo = new ComboState();
    /** Start of the last dash already taken into account. */
    public long seenDashStart = Long.MIN_VALUE;
    /** Number of casts already taken into account. */
    public int seenCasts;
    /** Kind of weapon last seen in the main hand. */
    public WeaponKind seenKind = WeaponKind.NORMAL;

    /**
     * A dash, a spell or another kind of weapon since the last call cuts the current hit. Call before
     * every press and every tick.
     */
    public void applyCuts(long lastDashStart, int castCount, WeaponKind kind) {
        if (kind != seenKind) {
            seenKind = kind;
            combo.loseWeapon();
        }
        boolean dashed = lastDashStart != seenDashStart && lastDashStart != Long.MIN_VALUE;
        boolean cast = castCount != seenCasts;
        seenDashStart = lastDashStart;
        seenCasts = castCount;
        if (dashed || cast) {
            combo.cancel();
        }
    }
}
