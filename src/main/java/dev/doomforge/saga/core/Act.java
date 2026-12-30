package dev.doomforge.saga.core;

import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.twinblades.Form;
import java.util.List;

/**
 * Something that a player has done, told once, when it is known what came of it.
 *
 * @param tick   when it reached the first one; if it reached nobody, when it was done
 * @param whom   by entity number, the first one first: whoever it hurt, moved or stopped. Five in one sweep are one act
 * @param useful it reached somebody who fights the player, or kept something away from them
 * @param onBeat a strike that came on the beat of the one before
 */
public record Act(Kind kind, long tick, List<Integer> whom, boolean useful, boolean onBeat) {
    public Act {
        whom = List.copyOf(whom);
    }

    /** New ones go at the end. */
    public enum Kind {
        CHAIN, DASH, ROLL, SLIDE, LIFT, AIR, SLAM, PLUNGE,
        /** From a wall or a ledge. */
        WALL,
        /** Right after jumping off a wall. */
        NECK,
        ANSWER, CHARGED, CRITICAL,
        /** On whoever has no posture left. */
        BREAK,
        SILENT,
        /** A cut that stayed in the air. */
        HUNG,
        FOURTH,

        BOLT, REPULSION, AEGIS, FARNESS, CONVERGENCE,
        /** The light of the blade: it serves once one of its blows hurts somebody. */
        EDGE,
        /** The breath. */
        BLOW,

        /** A dash. One that turns out to be perfect is only that. */
        STEP, JUST_STEP,
        /** A roll on the ground. */
        TUMBLE,
        GLIDE,
        /** One for each blow that it stops, and one for each press that stops nothing. */
        GUARD,
        PARRY, JUST_PARRY,
        /** Parrying for somebody else. */
        COVER,
        FAREWELL,
        /** The roll out of a fall. */
        LAND,

        WIND_BLADE, STEEL_CROSS, COUNTER_EDGE, EDGE_STORM;

        public static Kind of(Move move) {
            return switch (move) {
                case CHAIN -> CHAIN;
                case DASH -> DASH;
                case ROLL -> ROLL;
                case CRITICAL -> CRITICAL;
                case SLIDE -> SLIDE;
                case LAUNCH -> LIFT;
                case AIR -> AIR;
                case SLAM -> SLAM;
                case ANSWER -> ANSWER;
                case CHARGED -> CHARGED;
                case WALL -> WALL;
                case THROAT -> NECK;
                case FINISHER -> BREAK;
                case SILENT -> SILENT;
                case PLUNGE -> PLUNGE;
            };
        }

        public static Kind of(Form form) {
            return switch (form) {
                case WIND_BLADE -> WIND_BLADE;
                case STEEL_CROSS -> STEEL_CROSS;
                case COUNTER_EDGE -> COUNTER_EDGE;
                case EDGE_STORM -> EDGE_STORM;
            };
        }
    }
}
