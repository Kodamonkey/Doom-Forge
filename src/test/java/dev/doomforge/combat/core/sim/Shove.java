package dev.doomforge.combat.core.sim;

import dev.doomforge.mobility.core.AirControl;
import dev.doomforge.mobility.core.Dir;

/** A body that a blow has pushed, as Minecraft does it: it leaves the ground, and the air holds it back less. */
final class Shove {
    private static final double GROUND = 0.6 * 0.91;
    private static final double AIR = 0.91;
    private static final double GRAVITY = 0.08;
    private static final double FALL_DRAG = 0.98;
    private static final double MOST_UP = 0.4;
    /** How quickly the player steers in the air: {@code MobilityTuning#airResponsiveness}. */
    private static final double STEERS = 0.5;
    private static final double STILL = 0.01;

    private double vx;
    private double vz;
    private double vy;
    private double y;
    private boolean aloft;

    /** @param ux where to, one block long along with {@code uz} */
    void by(double strength, double ux, double uz) {
        if (strength <= 0) return;
        vx = vx / 2 + ux * strength;
        vz = vz / 2 + uz * strength;
        if (!aloft) vy = Math.min(MOST_UP, vy / 2 + strength);
    }

    /** Something else moves this body now. Its height stays. */
    void stop() {
        vx = 0;
        vz = 0;
    }

    boolean aloft() { return aloft; }

    boolean moving() { return aloft || vy > 0 || Math.hypot(vx, vz) > STILL; }

    /** How far it goes on this tick. */
    Dir tick() {
        Dir step = new Dir(vx, vz);
        double drag = aloft ? AIR : GROUND;
        vx *= drag;
        vz *= drag;
        y += vy;
        vy = (vy - GRAVITY) * FALL_DRAG;
        aloft = y > 0;
        if (!aloft) {
            y = 0;
            vy = 0;
            if (Math.hypot(vx, vz) <= STILL) stop();
        }
        return step;
    }

    /** The player pushes the keys this way in the air, at this speed for whoever is on the ground. */
    void steer(double wantedX, double wantedZ) {
        double speed = Math.hypot(wantedX, wantedZ);
        if (!aloft || speed < STILL) return;
        Dir to = AirControl.steer(vx, vz, wantedX, wantedZ, speed, STEERS);
        vx = to.x();
        vz = to.z();
    }
}
