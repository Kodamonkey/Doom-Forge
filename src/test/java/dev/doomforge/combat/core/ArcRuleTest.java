package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.sorcery.core.Vec;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArcRuleTest {
    static final ComboTuning T = ComboTuning.defaults();
    static final Vec NORTH = new Vec(0, 0, -1);
    /** A target `yaw` degrees to the right of north (negative: left), `pitch` degrees up, at `dist`. */
    static TargetFacts at(int id, double yaw, double pitch, double dist, boolean eligible) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        Vec dir = new Vec(Math.sin(y) * Math.cos(p), Math.sin(p), -Math.cos(y) * Math.cos(p));
        return new TargetFacts(id, dir.scale(dist), dist, true, eligible);
    }

    @Test void principalIsClosestToCrosshair() {
        ArcResult r = ArcRule.select(NORTH, 3, List.of(at(1, 30, 0, 2, true), at(2, 5, 0, 2, true), at(3, -20, 0, 2, true)), T);
        assertEquals(2, r.principal());
        assertEquals(List.of(1, 3), r.secondaries());
    }
    @Test void secondariesNeedEligibility() {
        ArcResult r = ArcRule.select(NORTH, 3, List.of(at(1, 5, 0, 2, true), at(2, 30, 0, 2, false)), T);
        assertEquals(List.of(), r.secondaries());
    }
    @Test void principalNeedsNoEligibility() {
        assertEquals(7, ArcRule.select(NORTH, 3, List.of(at(7, 0, 0, 2, false)), T).principal());
    }
    @Test void arcIsInclusiveAtHalfAngle() {
        assertEquals(1, ArcRule.select(NORTH, 3, List.of(at(1, 50, 0, 2, true)), T).principal());
        assertFalse(ArcRule.select(NORTH, 3, List.of(at(1, 50.5, 0, 2, true)), T).hitsAnything());
    }
    @Test void verticalCountsToo() {
        assertFalse(ArcRule.select(NORTH, 3, List.of(at(1, 0, 60, 2, true)), T).hitsAnything());
    }
    @Test void reachIsStrict() {
        assertFalse(ArcRule.select(NORTH, 3, List.of(at(1, 0, 0, 3.0, true)), T).hitsAnything());
        assertTrue(ArcRule.select(NORTH, 3, List.of(at(1, 0, 0, 2.99, true)), T).hitsAnything());
    }
    @Test void hiddenTargetsIgnored() {
        TargetFacts hidden = new TargetFacts(1, NORTH.scale(2), 2, false, true);
        assertFalse(ArcRule.select(NORTH, 3, List.of(hidden), T).hitsAnything());
    }
    @Test void eyeInsideBoxCountsAsCentered() {
        TargetFacts inside = new TargetFacts(4, Vec.ZERO, 0, true, true);
        assertEquals(4, ArcRule.select(NORTH, 3, List.of(at(1, 10, 0, 1, true), inside), T).principal());
    }
    @Test void tieGoesToNearer() {
        assertEquals(2, ArcRule.select(NORTH, 3, List.of(at(1, 0, 0, 2.5, true), at(2, 0, 0, 1.5, true)), T).principal());
    }
    @Test void badLookHitsNothing() {
        assertFalse(ArcRule.select(Vec.ZERO, 3, List.of(at(1, 0, 0, 2, true)), T).hitsAnything());
    }
    @Test void bystandersAreOnlyHitWhenAimedAt() {
        assertFalse(ArcRule.select(NORTH, 3, List.of(at(1, 40, 0, 2, false)), T).hitsAnything());
        assertEquals(1, ArcRule.select(NORTH, 3, List.of(at(1, 3, 0, 2, false)), T).principal());
    }
    @Test void bystanderCloserToTheCrosshairDoesNotShieldTheEnemy() {
        ArcResult r = ArcRule.select(NORTH, 3, List.of(at(1, 20, 0, 2, false), at(2, 30, 0, 2, true)), T);
        assertEquals(new ArcResult(2, List.of()), r);
    }
    @Test void bystanderNearTheCrosshairDoesNotStealTheHit() {
        ArcResult r = ArcRule.select(NORTH, 3, List.of(at(1, 3, 0, 2, false), at(2, 4, 0, 2, true)), T);
        assertEquals(new ArcResult(2, List.of()), r);
    }
    @Test void bystanderRightUnderTheCrosshairIsHitEvenNextToAnEnemy() {
        ArcResult r = ArcRule.select(NORTH, 3, List.of(at(1, 0, 0, 2, false), at(2, 4, 0, 2, true)), T);
        assertEquals(new ArcResult(1, List.of(2)), r);
    }
}
