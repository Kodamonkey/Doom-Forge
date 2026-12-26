package dev.doomforge.combat.core.twinblades;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.HitSpec;
import java.util.List;
import org.junit.jupiter.api.Test;

class SecondEdgeTest {
    private static final HitSpec HIT = new HitSpec(2, 5, 0.8f, 0.1f);
    private final SecondEdge edge = new SecondEdge();

    @Test
    void theOtherBladeCutsTwoTicksLaterForAFraction() {
        edge.follow(100, 1, HIT, 100 - 2);
        assertEquals(List.of(), edge.due(100));
        assertEquals(List.of(), edge.due(101));
        List<SecondEdge.Echo> cuts = edge.due(102);
        assertEquals(1, cuts.size());
        assertEquals(1, cuts.getFirst().hit());
        assertEquals(0.12f, cuts.getFirst().spec().damageFraction(), 1e-6);
        assertEquals(0, cuts.getFirst().spec().knockback());
        assertEquals(List.of(), edge.due(103), "once");
    }

    @Test
    void theCriticalHasNone() {
        edge.follow(100, ComboState.CRITICAL, HIT, 100 - 2);
        assertEquals(List.of(), edge.due(110));
    }

    @Test
    void whatCutsTheHitCutsItsEcho() {
        edge.follow(100, 0, HIT, 100 - 2);
        edge.cancel();
        assertEquals(List.of(), edge.due(102));
    }

    @Test
    void quickHitsKeepOneEach() {
        edge.follow(100, 0, HIT, 100 - 2);
        edge.follow(101, 1, HIT, 101 - 2);
        assertEquals(List.of(0), edge.due(102).stream().map(SecondEdge.Echo::hit).toList());
        assertEquals(List.of(1), edge.due(103).stream().map(SecondEdge.Echo::hit).toList());
    }

    @Test
    void aLateTickGivesThemAllInOrder() {
        edge.follow(100, 0, HIT, 100 - 2);
        edge.follow(101, 1, HIT, 101 - 2);
        assertEquals(List.of(0, 1), edge.due(120).stream().map(SecondEdge.Echo::hit).toList());
    }

    /** A critical on somebody open may start between a hit and its echo: whoever reacts to it does so to the hit. */
    @Test
    void anEchoBelongsToTheHitItRepeats() {
        edge.follow(100, 0, HIT, 98);
        assertEquals(98, edge.due(102).getFirst().since());
    }
}
