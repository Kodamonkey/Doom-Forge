package dev.doomforge.lesson.core;

import java.util.ArrayList;
import java.util.List;

/**
 * What the shadow does in front of whoever is learning: a step, done well. The server makes the Mould strike by it and the
 * client moves the shadow by it, both counting from the same tick.
 *
 * @param ticks until it is over
 * @param warns when the blow of the Mould begins, or {@link #NO_BLOW}
 * @param lands when it lands
 */
public record Show(int ticks, int warns, int lands, List<Cue> cues, List<Leg> legs) {
    public static final int NO_BLOW = -1;
    /** The hole, in blocks from the middle of the room. */
    public static final double HOLE_FROM = 2.5;
    public static final double HOLE_TO = 6.5;

    /** They travel nowhere: each one is a gesture that the client has. */
    public enum Act { SLASH_1, SLASH_2, SLASH_3, DASH, LEAP, DASH_STRIKE, ROLL, ROLL_BACK, ROLL_STRIKE, GUARD, PARRY, CRITICAL }

    public record Cue(int tick, Act act) {}

    /** From one distance to another of the Mould, in a straight line, and up to so many blocks above the floor halfway. */
    record Leg(int from, int to, double start, double end, double up) {}

    public record Place(double away, double up) {}

    /** Time to look up before anything happens. */
    private static final int FIRST = 12;
    private static final int LAST = 18;
    /** As far as a sword reaches well. */
    private static final double NEAR = 2;
    private static final double START = 8;
    private static final int LINK = 7;

    public static Show of(LessonStep step) {
        int lands = FIRST + step.warning();
        Writer show = new Writer();
        switch (step.goal()) {
            case THREE_IN_A_ROW -> show.series(FIRST, LINK + 2);
            case TWO_ON_THE_BEAT -> show.series(FIRST, LINK);
            case TWO_SERIES -> show.series(FIRST, LINK).series(FIRST + 2 * LINK + 15, LINK);
            case OVER_THE_HOLE -> show.leg(FIRST, FIRST + 2, START, 6.6, 0).leg(FIRST + 2, FIRST + 9, 6.6, 1.8, 1)
                    .cue(FIRST, Act.DASH).cue(FIRST + 2, Act.LEAP);
            case DASH_STRIKE -> show.leg(FIRST, FIRST + 5, 6, NEAR, 0).cue(FIRST, Act.DASH).cue(FIRST + 4, Act.DASH_STRIKE);
            case THROUGH_AND_STRIKE -> show.leg(lands - 3, lands + 1, 4.8, NEAR, 0).cue(lands - 3, Act.DASH)
                    .cue(lands + 2, Act.DASH_STRIKE);
            case STRIKE_THEN_ROLL -> show.leg(FIRST + 4, FIRST + 10, NEAR, 4.5, 0).cue(FIRST, Act.SLASH_1)
                    .cue(FIRST + 4, Act.ROLL_BACK);
            case UNDER -> show.leg(lands - 2, lands + 4, 4, 1.6, 0).cue(lands - 2, Act.ROLL);
            case UNDER_AND_STRIKE -> show.leg(lands - 2, lands + 4, 4, NEAR, 0).cue(lands - 2, Act.ROLL)
                    .cue(lands + 4, Act.ROLL_STRIKE);
            case PARRY_ONE, PARRY_TWO_OF_THREE, HAMMERING -> show.parry(lands);
            case MARKS_AND_HOLD -> show.series(FIRST, LINK).cue(FIRST + 2 * LINK + 12, Act.CRITICAL);
            case PARRY_AND_CRITICAL -> show.parry(lands).cue(lands + 10, Act.CRITICAL);
            case BREAK -> show.cue(FIRST, Act.CRITICAL);
        }
        return show.end(step.swing() == Swing.NONE ? NO_BLOW : FIRST, step.swing() == Swing.NONE ? NO_BLOW : lands);
    }

    public Place at(double tick) {
        double away = legs.isEmpty() ? NEAR : legs.getFirst().start();
        for (Leg leg : legs) {
            if (tick >= leg.to()) {
                away = leg.end();
            } else if (tick > leg.from()) {
                double share = (tick - leg.from()) / (leg.to() - leg.from());
                return new Place(leg.start() + (leg.end() - leg.start()) * share, leg.up() * 4 * share * (1 - share));
            }
        }
        return new Place(away, 0);
    }

    private static final class Writer {
        private final List<Cue> cues = new ArrayList<>();
        private final List<Leg> legs = new ArrayList<>();

        Writer cue(int tick, Act act) {
            cues.add(new Cue(tick, act));
            return this;
        }

        Writer leg(int from, int to, double start, double end, double up) {
            legs.add(new Leg(from, to, start, end, up));
            return this;
        }

        Writer series(int from, int every) {
            return cue(from, Act.SLASH_1).cue(from + every, Act.SLASH_2).cue(from + 2 * every, Act.SLASH_3);
        }

        Writer parry(int lands) { return cue(lands - 2, Act.GUARD).cue(lands, Act.PARRY); }

        Show end(int warns, int lands) {
            int last = Math.max(lands, cues.getLast().tick());
            return new Show(last + LAST, warns, lands, List.copyOf(cues), List.copyOf(legs));
        }
    }
}
