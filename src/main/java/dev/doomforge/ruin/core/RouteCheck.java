package dev.doomforge.ruin.core;

import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.StanceRules;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.stamina.core.StaminaTuning;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Which places of a drawing somebody reaches with these moves, in peace or paying for them in a fight. {@link Climb}
 * with the moves of the tree and of the gifts on top.
 */
public final class RouteCheck {
    /** What to believe of a jump. */
    public enum Margin {
        /** With room to spare: for a way that has to be there. */
        COMFORTABLE,
        /** Everything that the numbers allow, and a corner more: for a way that must not be there. */
        FARTHEST
    }

    /** Which cells: they are given by the middle of their floor. */
    public interface Where {
        boolean at(double x, double y, double z);
    }

    /** The moves that change where one gets to. The rest change nothing here. */
    private static final Set<MobilityMove> KNOWN = EnumSet.of(MobilityMove.DOUBLE_JUMP, MobilityMove.WALL_JUMP, MobilityMove.DASH,
            MobilityMove.LEDGE, MobilityMove.VAULT);
    private static final double DOUBLE_FARTHER = 2.5;
    private static final double DASH_FARTHER = 3;
    /** Ticks of hanging that a climb takes. */
    private static final int HANGING = 10;

    private final Canvas canvas;
    private final Spot from;
    private final Margin margin;
    private final Where smooth;
    private final Where shut;

    private RouteCheck(Canvas canvas, Spot from, Margin margin, Where smooth, Where shut) {
        this.canvas = canvas;
        this.from = from;
        this.margin = margin;
        this.smooth = smooth;
        this.shut = shut;
    }

    public RouteCheck(Canvas canvas, Spot from) {
        this(canvas, from, Margin.COMFORTABLE, (x, y, z) -> false, (x, y, z) -> false);
    }

    public RouteCheck with(Margin other) {
        return new RouteCheck(canvas, from, other, smooth, shut);
    }

    /** Edges that no hand holds. */
    public RouteCheck smooth(Where where) {
        return new RouteCheck(canvas, from, margin, where, shut);
    }

    /** Where nobody may stand: to ask for a way that does not go through there. */
    public RouteCheck without(Where where) {
        return new RouteCheck(canvas, from, margin, smooth, where);
    }

    /**
     * @param inFight every move is paid, and nobody stops to get their breath back: one full bar has to be enough for
     *                all of the way
     */
    public Climb reaches(Set<MobilityMove> moves, boolean inFight) {
        return new Climb(canvas, from, leaps(moves), inFight ? StaminaTuning.defaults().max() : Float.POSITIVE_INFINITY, smooth, shut,
                margin == Margin.FARTHEST);
    }

    /** Heights as the table of the height rules: from 3 blocks with an edge to 5 with the double jump and a wall. */
    private List<Leap> leaps(Set<MobilityMove> moves) {
        boolean most = margin == Margin.FARTHEST;
        MobilityTuning tuning = MobilityTuning.defaults();
        List<Leap> leaps = new ArrayList<>();
        leaps.add(Leap.PLAIN);
        if (moves.contains(MobilityMove.VAULT)) {
            leaps.add(new Leap(3, most ? 2.5 : 1.5, 0, Leap.Hands.LOW, false));
        }
        Set<MobilityMove> air = EnumSet.noneOf(MobilityMove.class);
        air.addAll(moves);
        air.retainAll(KNOWN);
        air.remove(MobilityMove.LEDGE);
        air.remove(MobilityMove.VAULT);
        List<MobilityMove> list = List.copyOf(air);
        for (int some = 0; some < 1 << list.size(); some++) {
            double up = most ? 2.5 : 2;
            double far = Leap.PLAIN.farthest();
            float cost = 0;
            boolean wall = false;
            for (int i = 0; i < list.size(); i++) {
                if ((some >> i & 1) == 0) {
                    continue;
                }
                MobilityMove move = list.get(i);
                cost += tuning.cost(move);
                switch (move) {
                    case DOUBLE_JUMP -> {
                        up += most ? 2.5 : 2;
                        far += DOUBLE_FARTHER;
                    }
                    case WALL_JUMP -> {
                        up += most ? 2.75 : 2;
                        wall = true;
                    }
                    case DASH -> far += DASH_FARTHER;
                    default -> throw new IllegalArgumentException("not in the air: " + move);
                }
            }
            if (some != 0) {
                leaps.add(new Leap((int) up, far, cost, Leap.Hands.NONE, wall));
            }
            if (moves.contains(MobilityMove.LEDGE)) {
                leaps.add(new Leap((int) (up + (most ? 3.8 : 4)), far, cost + HANGING * StanceRules.of(Stance.LEDGE).upkeep().perTick(true),
                        Leap.Hands.EDGE, wall));
            }
        }
        return leaps;
    }
}
