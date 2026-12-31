package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.combat.core.WeaponKind;
import java.util.Locale;

/** Names of the combat animations. */
public final class CombatClips {
    /** The arms thrown open: a broken guard, or a hit that was parried. */
    public static final String REELING = DoomForge.MOD_ID + ":guard_break";
    /** The blade thrown back by a rival's guard. */
    public static final String BOUNCE = DoomForge.MOD_ID + ":sword_bounce";

    /** Falling with the weapon ahead: a loop, until the ground. */
    public static final String PLUNGE = DoomForge.MOD_ID + ":plunge";
    public static final String PLUNGE_LANDING = DoomForge.MOD_ID + ":plunge_landing";

    /** Out of a dash and out of a roll, with the new core. */
    public static final String DASH_HIT = DoomForge.MOD_ID + ":dash_hit";
    public static final String ROLL_HIT = DoomForge.MOD_ID + ":roll_hit";
    public static final String SLIDE_HIT = DoomForge.MOD_ID + ":slide_hit";

    /** Throwing somebody up, the two strikes of the air and the slam that ends them, with the new core. */
    public static final String LAUNCH = DoomForge.MOD_ID + ":launch";
    public static final String SLAM = DoomForge.MOD_ID + ":slam";
    /** With one hand, hanging from an edge by the other. */
    public static final String WALL_HIT = DoomForge.MOD_ID + ":wall_hit";

    private CombatClips() {
    }

    /** The clip of hit number {@code index} (from 0) of the combo, or of the critical. */
    public static String hit(int index) {
        if (index == ComboState.CRITICAL) {
            return DoomForge.MOD_ID + ":sword_critical";
        }
        return DoomForge.MOD_ID + ":sword_slash_" + (index + 1);
    }

    /** The clip of the strike of the air in this place, from 0. */
    public static String air(int index) {
        return DoomForge.MOD_ID + ":air_slash_" + (Math.clamp(index, 0, 1) + 1);
    }

    /** The clip of a strike of this kind, in this place of the combo. */
    public static String of(Move move, int index) {
        return switch (move) {
            case DASH -> DASH_HIT;
            case ROLL -> ROLL_HIT;
            case SLIDE -> SLIDE_HIT;
            case LAUNCH -> LAUNCH;
            case AIR -> air(index);
            case SLAM -> SLAM;
            case WALL -> WALL_HIT;
            case SILENT -> DASH_HIT;
            default -> hit(index);
        };
    }

    /** The clip of a silent strike. Provisional: they are those of other strikes. */
    public static String silent(SilentStrike.Way way) {
        return switch (way) {
            case BEHIND, TRAIL -> DASH_HIT;
            case ABOVE -> SLAM;
            case LEDGE -> WALL_HIT;
        };
    }

    /** Whether it is a hit of the combo, the critical, or what comes out of a dash, a roll, a slide or a jump. */
    public static boolean isStrike(String clip) {
        return clip.equals(DASH_HIT) || clip.equals(ROLL_HIT) || clip.equals(SLIDE_HIT)
                || clip.equals(hit(ComboState.CRITICAL)) || clip.equals(hit(0))
                || clip.equals(hit(1)) || clip.equals(hit(2)) || clip.equals(LAUNCH) || clip.equals(air(0)) || clip.equals(air(1))
                || clip.equals(SLAM) || clip.equals(WALL_HIT);
    }

    /** The raised guard with this kind of weapon: a loop. */
    public static String guard(WeaponKind kind) {
        return DoomForge.MOD_ID + ":guard_" + kind.name().toLowerCase(Locale.ROOT);
    }
}
