package dev.doomforge.mobility.core;

/** Rules for steering in mid-air (D-022, modified by D-036). */
public final class AirControl {
    private AirControl() {}

    /** Air control applies: airborne, none of the blocking flags, battle-mode gate passed, no dash running, input pressed. */
    public static boolean allowed(MobilityFacts facts, MobilityTuning tuning, boolean dashActive, boolean hasInput) {
        if (dashActive || !hasInput) return false;
        if (facts.has(Flag.GROUNDED) || facts.has(Flag.IN_FLUID) || facts.has(Flag.CLIMBING)
                || facts.has(Flag.RIDING) || facts.has(Flag.FLYING) || facts.has(Flag.GLIDING)
                || facts.has(Flag.SPECTATOR) || facts.has(Flag.MOVEMENT_LOCKED)) return false;
        return !tuning.requireBattleMode() || facts.has(Flag.BATTLE_MODE);
    }

    /**
     * Target air speed: the ground top speed for this input on a plain block, less the acceleration
     * vanilla itself adds in the air this tick, so the distance per tick in the air matches the ground.
     *
     * @param groundAccel |a| vanilla would add on default ground with this input
     * @param airAccel |a| vanilla adds in the air with this input (flying speed)
     */
    public static double targetSpeed(double groundAccel, double airAccel) {
        double drag = GroundMotion.drag(GroundMotion.DEFAULT_FRICTION);
        return Math.max(0.0, GroundMotion.topSpeed(groundAccel, drag) - airAccel);
    }

    /**
     * New horizontal velocity, steering toward the unit input direction (dx, dz) with target speed T.
     * At or below T: blend toward T * dir by the responsiveness. Above T (momentum): never add speed;
     * turn the direction toward the input keeping the speed, and when the input points against the
     * motion also bring the speed down toward T. Responsiveness 0 or no direction: no change.
     */
    public static Dir steer(double vx, double vz, double dx, double dz, double target, double responsiveness) {
        double r = Math.max(0.0, Math.min(1.0, responsiveness));
        double dlen = Math.hypot(dx, dz);
        if (r == 0.0 || dlen < DashMath.EPSILON) return new Dir(vx, vz);
        dx /= dlen;
        dz /= dlen;
        double t = Math.max(0.0, target);
        double speed = Math.hypot(vx, vz);
        if (speed <= t) {
            return new Dir(vx + (dx * t - vx) * r, vz + (dz * t - vz) * r);
        }
        double ux = vx / speed;
        double uz = vz / speed;
        double newSpeed = speed;
        if (ux * dx + uz * dz < 0) {
            newSpeed = speed + (t - speed) * r;
        }
        double bx = ux + (dx - ux) * r;
        double bz = uz + (dz - uz) * r;
        double blen = Math.hypot(bx, bz);
        if (blen < DashMath.EPSILON) {
            // Input exactly opposite with the halfway blend: brake only.
            bx = ux;
            bz = uz;
            blen = 1.0;
        }
        return new Dir(bx / blen * newSpeed, bz / blen * newSpeed);
    }
}
