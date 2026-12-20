package dev.doomforge.mobility.core;

/** Rules for steering in mid-air. */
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

    /** New horizontal velocity: v + a, never faster than |v|; unchanged when |v| > maxSpeed. */
    public static Dir steer(double vx, double vz, double ax, double az, double maxSpeed) {
        double speed = Math.hypot(vx, vz);
        if (speed > maxSpeed) return new Dir(vx, vz);
        double wx = vx + ax;
        double wz = vz + az;
        double wlen = Math.hypot(wx, wz);
        if (wlen > speed) {
            double k = speed / wlen;
            wx *= k;
            wz *= k;
        }
        return new Dir(wx, wz);
    }
}
