package dev.doomforge.combat.core.twinblades;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Which form a click from behind the guard gives: the first of the list that holds and has been learnt. */
public final class FormChoice {
    /** Longer ago than any window. */
    public static final int NEVER = Integer.MAX_VALUE;

    private static final double STORM_REACH = 4;
    private static final double COUNTER_REACH = 5;
    private static final double CROSS_REACH = 3;
    private static final int COUNTER_TICKS = 20;
    /** Adding a tick's share over and over leaves crumbs in the stamina. */
    private static final float CRUMBS = 1e-4f;
    /** The counter before the storm: a parry fills the streak, and whoever knew both would never see the counter. */
    private static final List<Form> ORDER = List.of(Form.COUNTER_EDGE, Form.EDGE_STORM, Form.STEEL_CROSS, Form.WIND_BLADE);

    private FormChoice() {}

    /** A photo of the player. As it comes, somebody without a light weapon and with nobody around. */
    public static final class Facts {
        /** A light weapon in the main hand. */
        public boolean light;
        /** The guard button is down and belongs to the guard. */
        public boolean covered;
        public Set<Form> known = Set.of();
        /** The three marks: the streak is worth a critical. */
        public boolean streakFull;
        /** Distance to the enemy that a strike would reach first, measured like the reach of any strike. */
        public double foeAt = Double.POSITIVE_INFINITY;
        /** Ticks since the last parry or the last blow dodged. */
        public int sinceDefence = NEVER;
        /** Distance to whoever gave that blow, if it is alive and in sight. */
        public double defendedAt = Double.POSITIVE_INFINITY;
        public float stamina;
    }

    /** Empty if none holds: the click does what it always does. Whether it can be paid for is asked to {@link #pays}. */
    public static Optional<Form> choose(Facts f) {
        return ORDER.stream().filter(form -> can(form, f) && holds(form, f, 0, 0)).findFirst();
    }

    public static boolean pays(Form form, Facts f) { return f.stamina + CRUMBS >= FormSpec.of(form).stamina(); }

    /**
     * For the server, about the form that a client says it began. It only has to hold by itself: one further down the
     * list than it could have been harms nobody.
     *
     * @param ticks  that the client may be late
     * @param blocks further that the enemy may be here than where the client saw it
     */
    public static boolean allows(Form told, Facts f, int ticks, double blocks) {
        return can(told, f) && pays(told, f) && holds(told, f, ticks, blocks);
    }

    private static boolean can(Form form, Facts f) { return f.light && f.covered && f.known.contains(form); }

    private static boolean holds(Form form, Facts f, int ticks, double blocks) {
        return switch (form) {
            case EDGE_STORM -> f.streakFull && f.foeAt <= STORM_REACH + blocks;
            case COUNTER_EDGE -> f.sinceDefence <= COUNTER_TICKS + ticks && f.defendedAt <= COUNTER_REACH + blocks;
            case STEEL_CROSS -> f.foeAt <= CROSS_REACH + blocks;
            case WIND_BLADE -> true;
        };
    }
}
