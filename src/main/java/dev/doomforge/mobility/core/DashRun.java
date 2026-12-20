package dev.doomforge.mobility.core;

/** State machine for one running dash: PUSH for N ticks, then EXIT once, then IDLE. */
public final class DashRun {
    private Dir dir = Dir.ZERO;
    private int remaining;
    private boolean exitPending;

    public void start(Dir dir, int ticks) {
        if (ticks <= 0) return;
        this.dir = dir;
        this.remaining = ticks;
        this.exitPending = false;
    }

    /** True while PUSH steps or the pending EXIT remain. */
    public boolean active() {
        return remaining > 0 || exitPending;
    }

    public Dir dir() {
        return dir;
    }

    /** PUSH exactly 'ticks' times, then EXIT once, then IDLE. */
    public DashStep step() {
        if (remaining > 0) {
            remaining--;
            if (remaining == 0) exitPending = true;
            return DashStep.PUSH;
        }
        if (exitPending) {
            exitPending = false;
            return DashStep.EXIT;
        }
        return DashStep.IDLE;
    }

    /** Ends a running dash: the next step() returns EXIT. No effect when idle. */
    public void stop() {
        if (remaining > 0) {
            remaining = 0;
            exitPending = true;
        }
    }

    /** Drops the dash with no EXIT: back to idle. For a world change, where there is nothing to clamp. */
    public void reset() {
        remaining = 0;
        exitPending = false;
        dir = Dir.ZERO;
    }
}
