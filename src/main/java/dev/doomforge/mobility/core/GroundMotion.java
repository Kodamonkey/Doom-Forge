package dev.doomforge.mobility.core;

import java.util.Optional;

/**
 * Responsive ground movement (D-035): the player starts and stops at once, at vanilla's top speed.
 *
 * <p>Vanilla's horizontal ground step is {@code v' = (v + a) * f}: travel adds the input
 * acceleration {@code a} (moveRelative), moves by {@code v + a}, then multiplies by
 * {@code f = friction * 0.91}. Its fixed point before the move is {@code v* = a * f / (1 - f)}.
 * Setting {@code v = v*} before travel makes this tick move at the top speed {@code |a| / (1 - f)}
 * and leaves {@code v*} after friction, so vanilla's own step keeps it there.
 */
public final class GroundMotion {
    /** Vanilla's default block friction (BlockBehaviour.Properties). */
    public static final float DEFAULT_FRICTION = 0.6F;
    /** Horizontal speed above this many times the full-input steady state is an external impulse. */
    public static final double EXTERNAL_SPEED_FACTOR = 1.5;
    /** A full forward impulse after vanilla's 0.98 factor (LivingEntity.aiStep). */
    static final double FULL_INPUT = 0.98;

    /** What is left of the horizontal speed after a tick in the air. */
    static final double AIR_DRAG = 0.91F;

    private GroundMotion() {}

    /** Per-tick horizontal drag on the ground: friction * 0.91F, in float like vanilla. */
    public static float drag(float friction) {
        return friction * 0.91F;
    }

    /** Vanilla's ground acceleration scale (LivingEntity.getFrictionInfluencedSpeed on the ground). */
    public static float acceleration(float speed, float friction) {
        return speed * (0.21600002F / (friction * friction * friction));
    }

    /**
     * Horizontal part of vanilla's Entity.getInputVector. The relative vector is (strafe, up, forward),
     * already scaled by 0.98; it is normalised when longer than 1. sin and cos are of the yaw, as the
     * caller computes them (vanilla uses Mth's lookup table).
     */
    public static Dir inputVector(double strafe, double up, double forward, double scale, double sin, double cos) {
        double lenSq = strafe * strafe + up * up + forward * forward;
        if (lenSq < 1.0E-7) return Dir.ZERO;
        if (lenSq > 1.0) {
            double len = Math.sqrt(lenSq);
            strafe /= len;
            forward /= len;
        }
        double x = strafe * scale;
        double z = forward * scale;
        return new Dir(x * cos - z * sin, z * cos + x * sin);
    }

    /** Fixed point of v' = (v + a) * drag, taken before the move: a * drag / (1 - drag). */
    public static Dir steadyState(Dir accel, double drag) {
        double k = drag / (1.0 - drag);
        return new Dir(accel.x() * k, accel.z() * k);
    }

    /** Distance per tick at the steady state: |v* + a| = |a| / (1 - drag). */
    public static double topSpeed(double accel, double drag) {
        return accel / (1.0 - drag);
    }

    /**
     * Responsive ground movement applies: on the ground on a plain block (default friction, speed
     * factor 1, not stuck, friction not discarded), with no knockback, no dash and no blocking flag.
     */
    public static boolean allowed(MobilityFacts facts, boolean dashActive, boolean hurt, boolean stuck,
            boolean discardFriction, float friction, float speedFactor) {
        if (dashActive || hurt || stuck || discardFriction) return false;
        if (friction != DEFAULT_FRICTION || speedFactor != 1.0F) return false;
        if (!facts.has(Flag.GROUNDED)) return false;
        return !(facts.has(Flag.IN_FLUID) || facts.has(Flag.CLIMBING) || facts.has(Flag.RIDING)
                || facts.has(Flag.FLYING) || facts.has(Flag.GLIDING) || facts.has(Flag.SPECTATOR)
                || facts.has(Flag.MOVEMENT_LOCKED));
    }

    /**
     * Same as {@link #respond(double, double, Dir, float)}, but also empty when the vertical velocity is
     * positive. On the ground it is normally about -0.078 at this point (gravity after the last move),
     * and the player's own jump runs later in the tick, so an upward velocity here always comes from
     * outside (a wind charge, an explosion, a bed bounce): its horizontal part must be kept.
     */
    public static Optional<Dir> respond(double vx, double vy, double vz, Dir accel, float speed) {
        if (vy > 0) return Optional.empty();
        return respond(vx, vz, accel, speed);
    }

    /**
     * Horizontal velocity to set before vanilla's travel on a plain block: the steady state for this
     * input, or zero without input. Empty when the current speed is above
     * {@link #EXTERNAL_SPEED_FACTOR} times the full-input steady state at this movement speed
     * (an external impulse that must not be overridden).
     *
     * @param accel the acceleration vanilla adds this tick (zero means no input)
     * @param speed the player's movement speed (LivingEntity.getSpeed)
     */
    public static Optional<Dir> respond(double vx, double vz, Dir accel, float speed) {
        double drag = drag(DEFAULT_FRICTION);
        double fullSteady = FULL_INPUT * acceleration(speed, DEFAULT_FRICTION) * drag / (1.0 - drag);
        if (Math.hypot(vx, vz) > EXTERNAL_SPEED_FACTOR * fullSteady) return Optional.empty();
        if (accel.isZero()) return Optional.of(Dir.ZERO);
        return Optional.of(steadyState(accel, drag));
    }
}
