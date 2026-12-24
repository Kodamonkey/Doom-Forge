package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboState;

/** One player's combo on one side, with what was last seen of the things that cut it short. */
public final class CombatData {
    public final ComboState combo = new ComboState();
    /** Start of the last dash already taken into account. */
    public long seenDashStart = Long.MIN_VALUE;
    /** Number of casts already taken into account. */
    public int seenCasts;

    /** A dash or a spell since the last call cuts the current hit. Call before every press and every tick. */
    public void applyCuts(long lastDashStart, int castCount) {
        boolean dashed = lastDashStart != seenDashStart && lastDashStart != Long.MIN_VALUE;
        boolean cast = castCount != seenCasts;
        seenDashStart = lastDashStart;
        seenCasts = castCount;
        if (dashed || cast) {
            combo.cancel();
        }
    }
}
