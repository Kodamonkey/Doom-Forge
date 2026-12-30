package dev.doomforge.mobility.core;

import java.util.List;

/** A push with its own speed on each tick: PUSH for each of them, then EXIT once, then IDLE, like {@link DashRun}. */
public final class Push {
    /** Blocks per tick of a roll. */
    public static final List<Double> ROLL = List.of(0.60, 0.60, 0.50, 0.45, 0.35, 0.20);
    /** Of a slide. */
    public static final List<Double> SLIDE = List.of(0.42, 0.41, 0.40, 0.38, 0.36, 0.34, 0.32, 0.31, 0.29, 0.27, 0.25, 0.23,
            0.22, 0.22);

    /** Whoever goes for a foe stops this far from it. */
    private static final double KEPT_DISTANCE = 0.9;

    private Dir dir = Dir.ZERO;
    private List<Double> speeds = List.of();
    private int next;
    private boolean exitPending;
    private double speed;

    /** @param speeds blocks on each tick */
    public void start(Dir dir, List<Double> speeds) {
        this.dir = dir;
        this.speeds = speeds;
        next = 0;
        exitPending = !speeds.isEmpty();
    }

    /** True while PUSH steps or the pending EXIT remain. */
    public boolean active() { return exitPending; }

    public Dir dir() { return dir; }

    public DashStep step() {
        speed = 0;
        if (next < speeds.size()) {
            speed = speeds.get(next++);
            return DashStep.PUSH;
        }
        if (exitPending) {
            exitPending = false;
            return DashStep.EXIT;
        }
        return DashStep.IDLE;
    }

    /** Blocks of the PUSH that {@link #step} has just given; 0 after any other step. */
    public double speed() { return speed; }

    /** Ends it: the next step is EXIT. No effect when idle. */
    public void stop() { next = speeds.size(); }

    /** Drops it with no EXIT. */
    public void reset() {
        stop();
        exitPending = false;
        dir = Dir.ZERO;
    }

    /** This speed, or what is left until the kept distance from a foe that is so far. */
    public static double upTo(double speed, double foeDistance) {
        return Math.clamp(foeDistance - KEPT_DISTANCE, 0, speed);
    }
}
