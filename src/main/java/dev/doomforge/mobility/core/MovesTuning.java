package dev.doomforge.mobility.core;

/** Tunable numbers for the wall jump, the ash glide and the jump after a dash. Speeds are blocks per tick. */
public record MovesTuning(int maxWallJumps, float wallJumpCost, double wallJumpUp, double wallJumpPush,
        double wallReach, int wallSteerTicks, double glideFall, double glideSpeed, float glideCostPerSecond,
        int dashJumpTicks, double dashJumpFactor) {

    public static MovesTuning defaults() {
        return new MovesTuning(3, 1.0f, 0.44, 0.36, 0.3, 6, 0.12, 0.42, 1.5f, 4, 1.35);
    }

    public float glideCostPerTick() {
        return glideCostPerSecond / 20f;
    }
}
