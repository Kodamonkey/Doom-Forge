package dev.doomforge.combat.core;

import dev.doomforge.foe.core.FoeRank;

/** The strike on whoever has not found the player out: whom it takes, from where, and what becomes of them. */
public final class SilentStrike {
    /** From the middle of the player to the body, along the floor. */
    public static final double REACH = 3;
    /** Between the feet of both. */
    private static final double STEP = 1.5;
    /** The same for whoever comes down on somebody: that is where the last ticks of a fall take them. */
    static final double BELOW = 5;
    /** Blocks fallen from which it is a strike from above. */
    private static final double FALLEN = 1.5;
    /** From the edge that the hands hold. */
    private static final double BY_THE_EDGE = 1.6;
    /** Full width of where it looks for somebody, in degrees. */
    public static final double ARC = 100;
    /** Of all the health that a hard one can have. */
    private static final float SHARE = 0.35f;
    /** How long that one is open. */
    public static final int OPEN_TICKS = 40;
    /** Somebody who shouted so many ticks ago or less had not been heard yet by whoever clicked. */
    public static final int FORGIVEN = 4;

    private SilentStrike() {}

    public enum Way {
        /** The feet take the player there. */
        BEHIND,
        /** On top of them, out of a fall. */
        ABOVE,
        /** With one hand, and the other still on the edge. */
        LEDGE,
        /** Flying: {@link SilentTrail}. */
        TRAIL;

        public boolean flies() { return this == ABOVE || this == TRAIL; }
    }

    public enum Outcome { NOTHING, WOUNDS, KILLS }

    /** Where somebody is from the edge that the player hangs from. */
    public record Edge(double away, double rise) {}

    /**
     * Where somebody is.
     *
     * @param away   from the middle of the player to their body, along the floor
     * @param rise   how much higher than the player's their feet are
     * @param fallen blocks that the player has fallen by now
     * @param edge   null if they do not hang
     * @param trail  {@link SilentTrail#open}
     */
    public record Place(double away, double rise, double fallen, Edge edge, boolean trail) {}

    /**
     * How the player gets them, or null if they do not.
     *
     * @param slack blocks more than the player's own side says, for the server
     */
    public static Way way(Place p, double slack) {
        if (p.edge != null) {
            if (p.edge.away <= BY_THE_EDGE + slack && Math.abs(p.edge.rise) <= STEP + slack) return Way.LEDGE;
        } else if (p.away <= REACH + slack) {
            if (Math.abs(p.rise) <= STEP + slack && !(p.rise < 0 && p.fallen >= FALLEN)) return Way.BEHIND;
            if (p.rise <= 0 && p.rise >= -BELOW - slack && p.fallen >= FALLEN - slack / 4) return Way.ABOVE;
        }
        return p.trail && SilentTrail.reaches(p.away, p.rise, slack) ? Way.TRAIL : null;
    }

    /** @param spent it has had one in this fight already */
    public static Outcome outcome(FoeRank rank, boolean spent, Way way) {
        return switch (rank) {
            case COMMON -> Outcome.KILLS;
            case HARD -> spent || way == Way.LEDGE ? Outcome.NOTHING : Outcome.WOUNDS;
            case GUARDIAN -> Outcome.NOTHING;
        };
    }

    /** What a hard one is left with. It never dies of it. */
    public static float left(float health, float most) { return Math.min(health, Math.max(1, health - SHARE * most)); }
}
