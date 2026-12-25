package dev.doomforge.path.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.path.core.Road.Goal;
import dev.doomforge.path.core.Road.Leg;
import dev.doomforge.path.core.Road.Step;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class RoadTest {
    private final ProgressState state = new ProgressState();

    private double weight(PlaceKind kind) {
        return Road.next(state, true, false).legs().stream().filter(l -> l.kind() == kind).findFirst().map(Leg::weight).orElseThrow();
    }

    @Test
    void firstOfAllAForge() {
        assertEquals(new Step(Goal.FORGE, List.of(new Leg(PlaceKind.FORGE, 1))), Road.next(state, false, false));
    }

    @Test
    void aForgeAgainIfTheOnlyOneIsGone() {
        for (Seal seal : Seal.values()) state.grant(seal);
        assertEquals(Goal.FORGE, Road.next(state, false, true).goal());
    }

    @Test
    void thenTheGuardiansWhoseSealIsMissing() {
        state.grant(Seal.YSRA);
        Step step = Road.next(state, true, false);
        assertEquals(Goal.GUARDIAN, step.goal());
        assertEquals(List.of(PlaceKind.BASTION, PlaceKind.FOUNDRY), step.legs().stream().map(Leg::kind).toList());
    }

    @Test
    void theDungeonIsLeftForLater() {
        assertTrue(weight(PlaceKind.FOUNDRY) > 1.4 * weight(PlaceKind.BASTION));
        double before = weight(PlaceKind.FOUNDRY);
        state.grant(Seal.OREN);
        assertTrue(weight(PlaceKind.FOUNDRY) < before);
    }

    @Test
    void whatTheyHaveLearntPullsTowardsWhoItServesAgainst() {
        state.setKnown(List.of(Ability.DOUBLE_JUMP, Ability.AIR_DASH, Ability.WALL_JUMP));
        assertTrue(weight(PlaceKind.TOWER) < weight(PlaceKind.BASTION));
    }

    /** A weight of nothing would make distance not matter. */
    @Test
    void noWeightGetsNearZero() {
        state.setKnown(List.of(Ability.values()));
        for (Leg leg : Road.next(state, true, false).legs()) assertTrue(leg.weight() > 0.5, leg.toString());
    }

    @Test
    void withTheThreeSealsAnyLitForge() {
        for (Seal seal : Seal.values()) state.grant(seal);
        assertEquals(new Step(Goal.DOOR, List.of()), Road.next(state, true, false));
    }

    @Test
    void afterTheEndTheHeartsAndThenTheEcho() {
        for (Seal seal : Seal.values()) state.grant(seal);
        for (int i = 0; i < EmberSource.HEART.times(); i++) {
            assertEquals(Goal.HEART, Road.next(state, true, true).goal());
            state.award(EmberSource.HEART);
        }
        assertEquals(Road.echo(), Road.next(state, true, true));
    }

    @Test
    void everySealHasItsPlace() {
        assertEquals(List.of(Seal.values()).stream().map(PlaceKind::of).collect(Collectors.toSet()).size(), Seal.values().length);
        for (Seal seal : Seal.values()) assertEquals(seal, PlaceKind.of(seal).seal().orElseThrow());
    }
}
