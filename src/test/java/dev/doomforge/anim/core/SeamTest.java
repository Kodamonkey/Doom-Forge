package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SeamTest {
    private static final float MOMENT = 0.05f;

    /** A part that adds, at these degrees. */
    private static Seen x(float degrees) { return new Seen(null, new PartPose(degrees, 0, 0, 0, 0, 0), 1); }

    /** The same of one that is set. */
    private static Seen at(float degrees) { return Seen.of(new PartPose(degrees, 0, 0, 0, 0, 0), Mode.SET); }

    private static Seam still(Seen before, Seen after, float ticks) {
        return Seam.between(before, before, after, after, MOMENT, 0, ticks);
    }

    private static float degrees(Seen seen) { return (float) Math.toDegrees(seen.angles(0, 0, 0)[0]); }

    /** From rest to the first slash the forearm has 162 degrees to go: from a standstill, and never over 152 in a tick. */
    @ParameterizedTest @ValueSource(booleans = {true, false})
    void aLongWayStartsFromAStandstill(boolean set) {
        Seen after = set ? at(0) : x(0);
        Seam seam = still(set ? at(162) : x(162), after, 2);
        assertEquals(162, degrees(seam.on(after, 0)), 0.01);
        float fastest = 0;
        for (double t = 0; t < 2; t += 0.01) {
            fastest = Math.max(fastest, (degrees(seam.on(after, t)) - degrees(seam.on(after, t + 0.01))) / 0.01f);
        }
        assertEquals(152, fastest, 1);
        assertTrue(162 - degrees(seam.on(after, 0.1)) < 1);
        assertEquals(after, seam.on(after, 2));
        assertTrue(seam.over(2) && !seam.over(1.9));
    }

    /** Whatever its speed and however long the blend, it goes on as it went, and never far. */
    @ParameterizedTest @CsvSource({"20,6", "80,2", "-150,1.5", "279,6", "279,1"})
    void aPartInMotionGoesOnAsItWent(float speed, float ticks) {
        for (boolean set : new boolean[] {true, false}) {
            Seen after = set ? at(0) : x(0);
            Seen soon = set ? at(speed * MOMENT) : x(speed * MOMENT);
            Seam seam = Seam.between(after, soon, after, after, MOMENT, 0, ticks);
            assertEquals(speed, degrees(seam.on(after, 0.001)) / 0.001, Math.abs(speed) * 0.02);
            float furthest = 0;
            for (double t = 0; t <= ticks; t += 0.01) {
                furthest = Math.max(furthest, Math.abs(degrees(seam.on(after, t))));
            }
            assertTrue(furthest <= Seam.DEGREES + 0.1f, speed + ": " + furthest);
        }
    }

    @Test void aWholeTurnIsNoDifferenceAndTheRestGoesTheShortWay() {
        assertEquals(0, still(x(360), x(0), 2).gap().rotX());
        assertEquals(-120, still(x(240), x(0), 2).gap().rotX());
        assertEquals(-120, still(at(240), at(0), 2).gap().rotX(), 0.01);
    }

    /** Other angles of the same turn, as some clips have them, are no difference either. */
    @Test void theSameTurnByOtherAnglesIsNoDifference() {
        Seen one = Seen.of(new PartPose(30, 20, 10, 0, 0, 0), Mode.SET);
        Seen other = Seen.of(new PartPose(210, 160, 190, 0, 0, 0), Mode.SET);
        PartPose gap = still(one, other, 2).gap();
        assertEquals(0, Math.abs(gap.rotX()) + Math.abs(gap.rotY()) + Math.abs(gap.rotZ()), 0.01);
    }

    /** From the pose of the game to that of a clip, and back: straight from one to the other. */
    @Test void whatTheGameLeavesIsBlendedToo() {
        float ten = (float) Math.toRadians(10);
        Seen in = still(Seen.LIMP, at(90), 2).on(at(90), 1);
        assertEquals(0.5f, in.share(), 1e-4f);
        assertEquals(50, Math.toDegrees(in.angles(ten, 0, 0)[0]), 0.01);
        Seen out = still(at(90), Seen.LIMP, 2).on(Seen.LIMP, 1);
        assertEquals(50, Math.toDegrees(out.angles(ten, 0, 0)[0]), 0.01);
    }
}
