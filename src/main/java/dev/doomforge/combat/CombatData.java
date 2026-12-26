package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Footwork;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.StreakState;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/** One player's combo and guard on one side, with what was last seen of the things that cut it short. */
public final class CombatData {
    public final ComboState combo = new ComboState();
    public final GuardState guard = new GuardState();
    /** With the new core, what the feet do. */
    public final Footwork feet = new Footwork();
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
    /** Server only: where the last dash began, null before the first one, and where it went. */
    @Nullable
    public Vec3 dashFrom;
    public Dir dashDir = Dir.ZERO;
    /** Kind of weapon last seen in the main hand. */
    public WeaponKind seenKind = WeaponKind.NORMAL;

    public void dashed(Vec3 from, Dir dir) {
        dashFrom = from;
        dashDir = dir;
    }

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

    /**
     * The same with the new core, where a spell going out leaves the place in the combo as it was, holding one is up
     * to the flags, and the feet cut by themselves in {@link #moved}.
     */
    public void applyCuts(long now, int castCount, WeaponKind kind, int spellGrace) {
        if (kind != seenKind) {
            seenKind = kind;
            combo.loseWeapon();
        }
        if (castCount != seenCasts) {
            seenCasts = castCount;
            combo.cutBySpell(now, spellGrace);
        }
    }

    /**
     * With the new core, the player begins a movement. Before the hands do anything in this tick.
     *
     * @param early ticks that it may be heard of before its time; 0 on the player's own side
     */
    public void moved(MobilityMove move, long now, int dashTicks, int early) {
        switch (move) {
            case DASH -> {
                feet.dashed(now, dashTicks);
                combo.cutByFeet(now);
            }
            case ROLL -> {
                feet.rolled(now);
                combo.cutByRoll(now, early);
            }
            case DOUBLE_JUMP, WALL_JUMP -> feet.jumped();
            case GLIDE, PLUNGE -> {
            }
        }
    }

    /** With the new core, once per tick before the hands move: moving does not lose the place in the combo. */
    public void keepPlace(long now) {
        if (feet.moving(now)) {
            combo.remember(now);
        }
    }

    /**
     * With the new core, what the player's strikes hang on now.
     *
     * @param open there is somebody defenceless in front of them: {@link Openings#before}
     * @param pays there is stamina for a critical
     */
    public StrikeChoice.Facts strikeFacts(MoveTable table, boolean open, boolean pays, long now) {
        StrikeChoice.Facts facts = new StrikeChoice.Facts();
        facts.open = open;
        facts.paysCritical = pays;
        facts.moves = EnumSet.copyOf(StrikeChoice.ARENA);
        facts.moves.retainAll(table.moves());
        feet.read(facts, now);
        return facts;
    }
}
