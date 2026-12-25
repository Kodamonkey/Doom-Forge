package dev.doomforge.path.core;

import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What comes next for a player (first version design, section 3). */
public final class Road {
    /** Which abilities make each guardian easier. */
    private static final Map<Seal, Set<Ability>> HELP = Map.of(
            Seal.OREN, Set.of(Ability.STEADY_PULSE, Ability.FIRM_GUARD, Ability.DEEP_FINISH, Ability.DEEP_FLASK),
            Seal.YSRA, Set.of(Ability.DOUBLE_JUMP, Ability.AIR_DASH, Ability.WALL_JUMP, Ability.ASH_GLIDE),
            Seal.GORM, Set.of(Ability.PLUNGE, Ability.LONG_BREATH, Ability.DEEP_FINISH, Ability.DEEP_FLASK));
    private static final double HELPED = 0.08;
    /** The foundry is a whole dungeon: at first it has to be this much nearer than the others to go before them. */
    private static final double DUNGEON = 1.6;
    private static final double EACH_SEAL = 0.25;

    public enum Goal {
        /** A cold forge to light. */
        FORGE,
        /** A guardian whose seal is missing. */
        GUARDIAN,
        /** Any lit forge: the way down is open. */
        DOOR,
        /** After the ending: a heart of the fog that still gives an ember. */
        HEART,
        /** After the ending and with nothing else left: any lit forge, and down again. */
        ECHO
    }

    /** One kind of place that would do. The least distance times weight wins. */
    public record Leg(PlaceKind kind, double weight) {
    }

    /** @param legs empty when it is one of the player's own forges */
    public record Step(Goal goal, List<Leg> legs) {
        private static Step to(Goal goal, PlaceKind kind) { return new Step(goal, List.of(new Leg(kind, 1))); }
    }

    private Road() {
    }

    /**
     * @param lit      they have a forge that still burns
     * @param finished they have beaten the last smith
     */
    public static Step next(ProgressState state, boolean lit, boolean finished) {
        if (!lit) return Step.to(Goal.FORGE, PlaceKind.FORGE);
        if (finished) return afterTheEnd(state);
        if (state.doorOpen()) return new Step(Goal.DOOR, List.of());
        List<Leg> legs = new ArrayList<>();
        for (Seal seal : Seal.values()) {
            if (!state.has(seal)) legs.add(new Leg(PlaceKind.of(seal), weight(seal, state)));
        }
        return new Step(Goal.GUARDIAN, List.copyOf(legs));
    }

    /** For when there is no heart within reach either. */
    public static Step echo() {
        return new Step(Goal.ECHO, List.of());
    }

    private static Step afterTheEnd(ProgressState state) {
        return state.times(EmberSource.HEART) < EmberSource.HEART.times() ? Step.to(Goal.HEART, PlaceKind.HEART) : echo();
    }

    private static double weight(Seal seal, ProgressState state) {
        long help = HELP.get(seal).stream().filter(state::knows).count();
        double first = seal == Seal.GORM ? Math.max(1, DUNGEON - EACH_SEAL * state.seals().size()) : 1;
        return first - HELPED * help;
    }
}
