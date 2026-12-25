package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.StreakState;
import dev.doomforge.combat.core.WeaponKind;
import java.util.HashSet;
import java.util.Set;

/** One player's combo and guard on one side, with what was last seen of the things that cut it short. */
public final class CombatData {
    public final ComboState combo = new ComboState();
    public final GuardState guard = new GuardState();
    /** The guard as it is seen. */
    public final GuardPose pose = new GuardPose();
    /** Server only: clients read {@link CombatAttachments#streak}. */
    public final StreakState streak = new StreakState();
    /** Whom the plunge in progress has struck on the way down, by entity number. */
    public final Set<Integer> plungedThrough = new HashSet<>();
    /** What the plunge in progress has been counted for: however many times it strikes, it is one blow. */
    public boolean plungeWore;
    public boolean plungeConnected;
    /** Start of the last dash already taken into account. */
    public long seenDashStart = Long.MIN_VALUE;
    /** Number of casts already taken into account. */
    public int seenCasts;
    /** Number of charges started already taken into account. */
    public int seenCharges;
    /** Kind of weapon last seen in the main hand. */
    public WeaponKind seenKind = WeaponKind.NORMAL;

    /**
     * A dash, a spell or another kind of weapon since the last call cuts the current hit. Call before
     * every press and every tick. A charge cuts it too, even one already given up, but not its recovery.
     */
    public void applyCuts(long lastDashStart, int castCount, int chargeCount, WeaponKind kind) {
        if (kind != seenKind) {
            seenKind = kind;
            combo.loseWeapon();
        }
        if (chargeCount != seenCharges) {
            seenCharges = chargeCount;
            if (combo.active()) {
                combo.loseWeapon();
            }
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
