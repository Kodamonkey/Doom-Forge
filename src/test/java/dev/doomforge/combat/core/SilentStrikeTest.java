package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.SilentStrike.Edge;
import dev.doomforge.combat.core.SilentStrike.Outcome;
import dev.doomforge.combat.core.SilentStrike.Place;
import dev.doomforge.combat.core.SilentStrike.Way;
import dev.doomforge.foe.core.FoeRank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Whom a click takes without a sound, how, and what becomes of them. */
class SilentStrikeTest {
    private static Way way(double away, double rise, double fallen, boolean trail) {
        return SilentStrike.way(new Place(away, rise, fallen, null, trail), 0);
    }

    @ParameterizedTest
    @CsvSource({"3, 0, BEHIND", "3.01, 0, ", "0.5, 1.5, BEHIND", "0.5, 1.6, ", "2, -1.5, BEHIND", "2, -1.6, "})
    void fromBehindAtThreeBlocksAndOneAndAHalfUpOrDown(double away, double rise, Way expected) {
        assertEquals(expected, way(away, rise, 0, false));
    }

    @ParameterizedTest
    @CsvSource({"1, -3, 1.5, ABOVE", "1, -3, 1.4, ", "3, -2.5, 4, ABOVE", "3.1, -2, 4, ", "1, 1, 4, BEHIND"})
    void fallingAnyDropIsGood(double away, double rise, double fallen, Way expected) {
        assertEquals(expected, way(away, rise, fallen, false));
    }

    @Test void fallingItIsStillWithinReachOfTheLastFourTicks() {
        assertEquals(Way.ABOVE, way(0, -SilentStrike.BELOW, 5, false));
        assertNull(way(0, -SilentStrike.BELOW - 0.1, 5, false), "further down it is a plunge");
    }

    @ParameterizedTest
    @CsvSource({"1.6, 0, LEDGE", "1.7, 0, ", "1, 1.6, ", "0.4, -0.5, LEDGE"})
    void hangingOnlyWhoeverStandsByTheEdge(double fromEdge, double aboveEdge, Way expected) {
        assertEquals(expected, SilentStrike.way(new Place(0.8, 1.58 + aboveEdge, 0, new Edge(fromEdge, aboveEdge), false), 0));
    }

    @Test void hangingTheTrailStillLeavesTheEdge() {
        assertEquals(Way.TRAIL, SilentStrike.way(new Place(6, 1.6, 0, new Edge(5, 0), true), 0));
    }

    @ParameterizedTest
    @CsvSource({"7, 0, TRAIL", "7.1, 0, ", "5, 3, TRAIL", "5, 3.1, ", "5, -8, TRAIL", "5, -8.1, ", "2, 0, BEHIND"})
    void theTrailGetsSevenBlocksThreeUpAndEightDown(double away, double rise, Way expected) {
        assertEquals(expected, way(away, rise, 0, true));
    }

    @Test void theServerBelievesALittleMore() {
        Place place = new Place(4.5, 0, 0, null, false);
        assertNull(SilentStrike.way(place, 1));
        assertEquals(Way.BEHIND, SilentStrike.way(place, 2));
    }

    @Test void commonOnesDieAndHardOnesNever() {
        assertEquals(Outcome.KILLS, SilentStrike.outcome(FoeRank.COMMON, false, Way.BEHIND));
        assertEquals(Outcome.WOUNDS, SilentStrike.outcome(FoeRank.HARD, false, Way.BEHIND));
        assertEquals(Outcome.WOUNDS, SilentStrike.outcome(FoeRank.HARD, false, Way.TRAIL));
        assertEquals(Outcome.NOTHING, SilentStrike.outcome(FoeRank.HARD, true, Way.BEHIND), "once in each fight");
        assertEquals(Outcome.NOTHING, SilentStrike.outcome(FoeRank.HARD, false, Way.LEDGE), "nobody tears him off with one hand");
    }

    @ParameterizedTest
    @EnumSource(Way.class)
    void theGuardiansNever(Way way) {
        assertEquals(Outcome.NOTHING, SilentStrike.outcome(FoeRank.GUARDIAN, false, way));
    }

    @Test void aHardOneLosesThirtyFivePercentAndLives() {
        assertEquals(65, SilentStrike.left(100, 100), 1e-4);
        assertEquals(1, SilentStrike.left(20, 100), 1e-4);
        assertEquals(0.5, SilentStrike.left(0.5f, 100), 1e-4, "it never heals");
    }

    @ParameterizedTest
    @EnumSource(WeaponKind.class)
    void nineTicksAndTheContactOnTheFourthWithAnyWeapon(WeaponKind kind) {
        MoveSpec spec = MoveTableTest.table(kind).spec(Move.SILENT, 0);
        assertEquals(4, spec.windup());
        assertEquals(9, spec.duration());
        assertEquals(1, spec.active());
        assertEquals(3, spec.push().stream().mapToDouble(d -> d).sum(), 1e-9, "the feet get three blocks in those four");
        assertEquals(4, spec.push().size());
        assertFalse(spec.hasBeat());
    }
}
