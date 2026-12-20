package dev.doomforge.mobility.core;

/** Per-player, per-flight mobility bookkeeping. Not thread-safe; one instance per side. */
public final class MobilityState {
    private int airJumpsUsed;
    private int airDashesUsed;
    private int flight;
    private int airTicks;
    private boolean onGround = true;
    private MobilityMove lastMove;
    private long lastMoveTime;
    private boolean hasDash;
    private long dashStart;
    private int dashIFrames;

    public MobilityState() {}

    public int airJumpsUsed() { return airJumpsUsed; }

    public int airDashesUsed() { return airDashesUsed; }

    /** How many times the player has left the ground. */
    public int flight() { return flight; }

    /** Ticks since leaving the ground; 0 on the ground. */
    public int airTicks() { return airTicks; }

    public MobilityMove lastMove() { return lastMove; }

    public void record(MobilityMove move, long gameTime, MobilityTuning tuning) {
        if (move == MobilityMove.DOUBLE_JUMP) {
            airJumpsUsed++;
        } else {
            airDashesUsed++;
            hasDash = true;
            dashStart = gameTime;
            dashIFrames = tuning.dashIFrameTicks();
        }
        lastMove = move;
        lastMoveTime = gameTime;
    }

    public void tickGround(boolean grounded) {
        if (grounded) {
            land();
        } else {
            if (onGround) {
                flight++;
                onGround = false;
            }
            airTicks++;
        }
    }

    /** Resets charges and air time; keeps the last move and the dash window. */
    public void land() {
        airJumpsUsed = 0;
        airDashesUsed = 0;
        airTicks = 0;
        onGround = true;
    }

    public boolean tooSoon(long gameTime, MobilityTuning tuning, int slack) {
        if (lastMove == null) return false;
        return gameTime - lastMoveTime < Math.max(0, tuning.minGapAfter(lastMove) - slack);
    }

    public boolean invulnerableAt(long gameTime) {
        return hasDash && dashStart <= gameTime && gameTime <= dashStart + dashIFrames;
    }

    /**
     * Merges the server's charge counts into ours if the rejection belongs to the current flight.
     * Uses the maximum, never a plain copy: copying would give a charge back for any rejection
     * other than NO_CHARGES, and for a reply that arrives after a newer prediction. A rejection
     * must never refund a move.
     */
    public boolean applyRejection(int flight, int airJumpsUsed, int airDashesUsed) {
        if (flight != this.flight) return false;
        this.airJumpsUsed = Math.max(this.airJumpsUsed, airJumpsUsed);
        this.airDashesUsed = Math.max(this.airDashesUsed, airDashesUsed);
        return true;
    }
}
