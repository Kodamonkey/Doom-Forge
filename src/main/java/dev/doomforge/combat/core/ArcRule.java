package dev.doomforge.combat.core;

import dev.doomforge.sorcery.core.Vec;
import java.util.ArrayList;
import java.util.List;

/** Chooses the targets of a hit: those in front, in reach and in sight. */
public final class ArcRule {
    /** Angles closer than this, in degrees, count as equal. */
    private static final double ANGLE_EPSILON = 1e-6;
    /** How close to the crosshair, in degrees, a bystander must be to count as aimed at. */
    private static final double AIMED_DEGREES = 5.0;

    private ArcRule() {}

    /**
     * The target closest to the crosshair takes the hit; the other eligible ones in the arc are
     * secondaries. One that is not eligible (a pet, a villager, a cow) is only hit when aimed at: right
     * under the crosshair, or next to it with no eligible target in the arc.
     */
    public static ArcResult select(Vec look, double reach, List<TargetFacts> candidates, ComboTuning t) {
        return select(look, reach, candidates, t.arcDegrees());
    }

    /** @param arc full width, in degrees */
    public static ArcResult select(Vec look, double reach, List<TargetFacts> candidates, double arc) {
        if (look.normalized().equals(Vec.ZERO)) return ArcResult.NONE;
        List<TargetFacts> valid = new ArrayList<>();
        TargetFacts principal = null;
        double bestAngle = 0;
        for (TargetFacts c : candidates) {
            if (!c.visible() || !(c.boxDistance() < reach) || !c.toAim().isFinite()) continue;
            double angle = angleDegrees(look, c.toAim());
            if (angle > arc / 2 + ANGLE_EPSILON) continue;
            if (!c.secondaryEligible() && angle > AIMED_DEGREES) continue;
            valid.add(c);
            boolean tie = Math.abs(angle - bestAngle) < ANGLE_EPSILON;
            if (principal == null || (tie ? c.boxDistance() < principal.boxDistance() : angle < bestAngle)) {
                principal = c;
                bestAngle = angle;
            }
        }
        if (principal == null) return ArcResult.NONE;
        if (!principal.secondaryEligible() && bestAngle > ANGLE_EPSILON) {
            List<TargetFacts> eligible = candidates.stream().filter(TargetFacts::secondaryEligible).toList();
            ArcResult withoutBystanders = select(look, reach, eligible, arc);
            if (withoutBystanders.hitsAnything()) return withoutBystanders;
        }
        List<Integer> secondaries = new ArrayList<>();
        for (TargetFacts c : valid) {
            if (c != principal && c.secondaryEligible()) secondaries.add(c.id());
        }
        return new ArcResult(principal.id(), secondaries);
    }

    /** Angle between two directions; 0 if either has almost no length (eyes inside the target's box). */
    public static double angleDegrees(Vec a, Vec b) {
        Vec u = a.normalized();
        Vec v = b.normalized();
        Vec cross = new Vec(u.y() * v.z() - u.z() * v.y(), u.z() * v.x() - u.x() * v.z(),
                u.x() * v.y() - u.y() * v.x());
        // atan2 stays exact near 0 degrees, where acos of the dot product does not.
        return Math.toDegrees(Math.atan2(cross.length(), u.dot(v)));
    }
}
