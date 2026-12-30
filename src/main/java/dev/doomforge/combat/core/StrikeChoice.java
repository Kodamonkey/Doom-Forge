package dev.doomforge.combat.core;

import java.util.EnumSet;
import java.util.Set;

/** Which strike a click gives: the first of thirteen rows that holds. */
public final class StrikeChoice {
    /** What the Arena brings. The rows of the others do not hold yet. */
    public static final Set<Move> ARENA = Set.of(Move.CHAIN, Move.CRITICAL, Move.DASH, Move.ROLL,
            Move.SLIDE, Move.LAUNCH, Move.AIR, Move.SLAM, Move.ANSWER);

    /** What the critical on somebody open steps forward by itself, which is also how much further it may be asked for. */
    public static final double OPEN_STEP = 1.5;
    /** Full width of what counts as in front for it, in degrees. */
    public static final double OPEN_CONE = 100;

    private static final double BROKEN_REACH = 3.5;
    private static final double UNAWARE_REACH = 3;
    private static final int ANSWER_TICKS = 12;
    private static final int THROAT_TICKS = 8;
    private static final int MOVEMENT_TICKS = 4;

    private StrikeChoice() {}

    /** A photo of the player. As it comes, somebody on the ground with nothing going on; times count ticks. */
    public static final class Facts {
        /** What this weapon can do now. */
        public Set<Move> moves = EnumSet.of(Move.CHAIN);
        /** The button stays down. */
        public boolean held;
        /** Distance to a rival without posture. */
        public double brokenAt = Double.POSITIVE_INFINITY;
        /** Distance to an enemy that has not noticed the player. */
        public double unawareAt = Double.POSITIVE_INFINITY;
        /** A rival in front is defenceless. */
        public boolean open;
        /** Since a parry that did not open the rival. */
        public int sinceParry = StrikeWindow.NEVER;
        /** On a wall or hanging from a ledge. */
        public boolean onWall;
        public int sinceWallJump = StrikeWindow.NEVER;
        /** See {@link StrikeWindow#since}. */
        public int sinceDash = StrikeWindow.NEVER;
        /** Falling, looking down, with room below: {@link PlungeTuning#starts}. */
        public boolean plunging;
        /** With some strike of the air still to give. */
        public boolean airborne;
        /** Some strike of the air came out in this flight. */
        public boolean airStruck;
        /** All but the slam did. */
        public boolean airSpent;
        /** See {@link StrikeWindow#since}. Its strike comes only while it lasts. */
        public int sinceSlide = StrikeWindow.NEVER;
        /** See {@link StrikeWindow#since}. */
        public int sinceRoll = StrikeWindow.NEVER;
        /** The jump key came right after the click. */
        public boolean launching;
        /** The streak is worth a critical. */
        public boolean streakFull;
        /** There is stamina for a critical. */
        public boolean paysCritical = true;
    }

    /** @param row which one held, from 1 */
    public record Strike(int row, Move move) {}

    public static Strike choose(Facts f) {
        if (f.brokenAt <= BROKEN_REACH) {
            if (f.held && can(f, Move.FINISHER)) return new Strike(1, Move.FINISHER);
            if (can(f, Move.CRITICAL)) return new Strike(1, Move.CRITICAL);
        }
        if (f.unawareAt <= UNAWARE_REACH && can(f, Move.SILENT)) return new Strike(2, Move.SILENT);
        if (f.open && can(f, Move.CRITICAL)) return new Strike(3, Move.CRITICAL);
        if (f.sinceParry <= ANSWER_TICKS && can(f, Move.ANSWER)) return new Strike(4, Move.ANSWER);
        if (f.onWall && can(f, Move.WALL)) return new Strike(5, Move.WALL);
        if (f.sinceWallJump <= THROAT_TICKS && can(f, Move.THROAT)) return new Strike(6, Move.THROAT);
        if (f.sinceDash <= MOVEMENT_TICKS && can(f, Move.DASH)) return new Strike(7, Move.DASH);
        if (f.plunging && !f.airStruck && can(f, Move.PLUNGE)) return new Strike(8, Move.PLUNGE);
        if (f.airborne && can(f, Move.AIR)) {
            return new Strike(9, f.airSpent || f.airStruck && f.held ? Move.SLAM : Move.AIR);
        }
        if (f.sinceSlide == 0 && can(f, Move.SLIDE)) return new Strike(10, Move.SLIDE);
        if (f.sinceRoll <= MOVEMENT_TICKS && can(f, Move.ROLL)) return new Strike(11, Move.ROLL);
        if (f.launching && can(f, Move.LAUNCH)) return new Strike(12, Move.LAUNCH);
        if (f.held && f.streakFull && can(f, Move.CRITICAL)) return new Strike(13, Move.CRITICAL);
        return new Strike(13, f.held && can(f, Move.CHARGED) ? Move.CHARGED : Move.CHAIN);
    }

    /**
     * How far the server's count of the ticks since a movement is from the client's, which is believed if it would be
     * right a few of them earlier or later. What the strike is comes from {@link #choose(Facts, int)} with it.
     *
     * @param told what the client made of a press
     * @return the fewest ticks that make it right, or 0 if none do
     */
    public static int offset(Move told, Facts f, int slack) {
        for (int ticks = 0; ticks <= slack; ticks++) {
            if (choose(f, -ticks) == told) return -ticks;
            if (choose(f, ticks) == told) return ticks;
        }
        return 0;
    }

    /** The strike that the client gives while its count goes this far from ours. */
    public static Move choose(Facts f, int offset) { return strike(f, offset).move(); }

    /** The same with its row. */
    public static Strike strike(Facts f, int offset) {
        int dash = f.sinceDash;
        int slide = f.sinceSlide;
        int roll = f.sinceRoll;
        f.sinceDash = shifted(dash, offset);
        f.sinceSlide = shifted(slide, offset);
        f.sinceRoll = shifted(roll, offset);
        Strike strike = choose(f);
        f.sinceDash = dash;
        f.sinceSlide = slide;
        f.sinceRoll = roll;
        return strike;
    }

    private static int shifted(int since, int ticks) {
        return since == StrikeWindow.NEVER ? since : Math.max(0, since + ticks);
    }

    private static boolean can(Facts f, Move move) {
        return f.moves.contains(move) && (move != Move.CRITICAL || f.paysCritical);
    }
}
