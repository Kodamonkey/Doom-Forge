package dev.doomforge.mobility.core;

/** Per-player, per-flight mobility bookkeeping. Not thread-safe; one instance per side. */
public final class MobilityState {
    /** A plunge that falls less than this in a tick is not falling. */
    private static final double STUCK_FALL = 0.3;
    /** How long after a perfect landing roll the jump is a longer one: the roll and a moment more. */
    public static final int TUMBLE_JUMP_TICKS = Roll.TICKS + 10;

    private int airJumpsUsed;
    private int airDashesUsed;
    private int wallJumpsUsed;
    private Wall lastWall;
    private boolean gliding;
    private long glidingSince;
    private int flight;
    private int airTicks;
    private boolean onGround = true;
    private MobilityMove lastMove;
    private long lastMoveTime;
    private boolean hasDash;
    private long dashStart;
    private int dashIFrames;
    private boolean dashFromGround;
    /** From when the next roll or slide may start. */
    private long stanceFrom = Long.MIN_VALUE;
    /** The last dash dodged a blow at the last moment. */
    private boolean perfectStep;
    private boolean momentum;
    /** Of the last landing roll that came at the last moment: the ground dash needs no rest, and a jump keeps more speed. */
    private boolean dashRested;
    private long leapUntil = Long.MIN_VALUE;
    private boolean plunging;
    private double plungeTop;
    private double plungeLastY;
    private int plungeStuck;
    private long recoverUntil = Long.MIN_VALUE;
    private long softUntil = Long.MIN_VALUE;
    private final Tumble tumble = new Tumble();
    private final Grip grip = new Grip();

    public MobilityState() {}

    public int airJumpsUsed() { return airJumpsUsed; }

    public int airDashesUsed() { return airDashesUsed; }

    public int wallJumpsUsed() { return wallJumpsUsed; }

    /** Charges of this move spent in this flight. */
    int used(MobilityMove move) {
        return switch (move) {
            case DOUBLE_JUMP -> airJumpsUsed;
            case DASH -> airDashesUsed;
            case WALL_JUMP -> wallJumpsUsed;
            case GLIDE, PLUNGE, ROLL, SLIDE, LEDGE, CLIMB_UP, LEDGE_JUMP, VAULT -> 0;
        };
    }

    /** The wall of the last wall jump of this flight, or null. */
    public Wall lastWall() { return lastWall; }

    /** The ash wings are open. */
    public boolean gliding() { return gliding; }

    /** Game time at which the wings opened for the last time. */
    public long glidingSince() { return glidingSince; }

    public void stopGliding() { gliding = false; }

    /** In the jump that came out of a dash, until landing. */
    public boolean momentum() { return momentum; }

    /** On the way down in a plunge. It ends with {@link #endPlunge}, not by touching the ground. */
    public boolean plunging() { return plunging; }

    /** @param fallen blocks already fallen when it starts */
    public void startPlunge(double y, double fallen) {
        plunging = true;
        plungeTop = y + Math.max(0, fallen);
        plungeLastY = y;
        plungeStuck = 0;
    }

    /** Blocks fallen at this height, counted from the top of the fall in which the plunge started. */
    public double plungeFallen(double y) { return Math.max(0, plungeTop - y); }

    /** The height at the end of the last tick of the plunge. */
    public double plungeLastY() { return plungeLastY; }

    /** Once per tick of the plunge. True if something in the air (a cobweb) has held it for {@code patience} ticks. */
    public boolean plungeStuck(double y, int patience) {
        plungeStuck = plungeLastY - y < STUCK_FALL ? plungeStuck + 1 : 0;
        plungeLastY = y;
        return plungeStuck >= patience;
    }

    public void endPlunge() { plunging = false; }

    /** After landing from a plunge, no move until then. */
    public void recoverUntil(long gameTime) { recoverUntil = gameTime; }

    public boolean recovering(long gameTime) { return gameTime < recoverUntil; }

    /** How many times the player has left the ground. */
    public int flight() { return flight; }

    /** Ticks since leaving the ground; 0 on the ground. */
    public int airTicks() { return airTicks; }

    public MobilityMove lastMove() { return lastMove; }

    /**
     * Books an accepted move. A dash started on the ground ({@code grounded}) uses no air charge;
     * like an air dash, it becomes the last move and opens the i-frame window.
     */
    public void record(MobilityMove move, long gameTime, MobilityTuning tuning, boolean grounded) {
        record(move, gameTime, tuning, grounded, null);
    }

    /** Books the move that was accepted with these facts. */
    public void record(MobilityMove move, MobilityFacts facts, MobilityTuning tuning) {
        if (move == MobilityMove.LEDGE) grip.take(facts.ledge());
        record(move, facts.gameTime(), tuning, facts.has(Flag.GROUNDED), facts.wall());
    }

    /** Until then no fall hurts. */
    public void fallsSoftly(long until) { softUntil = until; }

    public boolean softly(long gameTime) { return gameTime < softUntil; }

    /** The edge that the hands hold, or held last. */
    public Grip grip() { return grip; }

    private void record(MobilityMove move, long gameTime, MobilityTuning tuning, boolean grounded, Wall wall) {
        gliding = move == MobilityMove.GLIDE;
        if (move != MobilityMove.LEDGE) grip.letGo(gameTime);
        switch (move) {
            case DOUBLE_JUMP -> airJumpsUsed++;
            case DASH -> {
                if (!grounded) {
                    airDashesUsed++;
                }
                plunging = false;
                hasDash = true;
                dashStart = gameTime;
                dashIFrames = tuning.dashIFrameTicks();
                dashFromGround = grounded;
                perfectStep = false;
                dashRested = false;
            }
            case WALL_JUMP -> {
                wallJumpsUsed++;
                lastWall = wall;
                grip.touched(wall);
            }
            case GLIDE -> {
                glidingSince = gameTime;
                return; // Wings hold nothing else back.
            }
            case PLUNGE -> momentum = false;
            case LEDGE -> {
                momentum = false;
                return; // Whatever comes out of it comes at once.
            }
            case CLIMB_UP, VAULT -> {
                momentum = false;
                return;
            }
            case LEDGE_JUMP -> {}
            case ROLL, SLIDE -> waitsAfter(move.stance(), gameTime);
        }
        lastMove = move;
        lastMoveTime = gameTime;
    }

    /**
     * A jump from the ground. Returns whether it comes out of a ground dash: during its push or in the ticks
     * after it, and only once per dash. Then its speed is kept until landing.
     */
    public boolean jumped(long gameTime, MobilityTuning tuning, int slack) {
        if (offTumble(gameTime, slack)) {
            leapUntil = Long.MIN_VALUE;
            momentum = true;
            return true;
        }
        int window = tuning.dashTicks() + tuning.moves().dashJumpTicks() + slack;
        if (!hasDash || !dashFromGround || gameTime < dashStart || gameTime - dashStart >= window) {
            return false;
        }
        dashFromGround = false;
        momentum = true;
        return true;
    }

    /** The key that may turn the next landing into a roll. */
    public Tumble tumble() { return tumble; }

    /** A fall ends in a roll now. Call after {@link #land}. */
    public void tumbled(long gameTime, boolean perfect) {
        waitsAfter(Stance.ROLL, gameTime);
        lastMove = MobilityMove.ROLL;
        lastMoveTime = gameTime;
        dashRested = perfect;
        leapUntil = perfect ? gameTime + TUMBLE_JUMP_TICKS : Long.MIN_VALUE;
    }

    /** Whether a jump now would come out of a perfect landing roll. */
    public boolean offTumble(long gameTime, int slack) {
        return leapUntil != Long.MIN_VALUE && gameTime <= leapUntil + slack;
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

    /** Resets charges and air time and closes the wings; keeps the last move and the dash window. */
    public void land() {
        airJumpsUsed = 0;
        airDashesUsed = 0;
        wallJumpsUsed = 0;
        lastWall = null;
        gliding = false;
        momentum = false;
        airTicks = 0;
        onGround = true;
        grip.touched();
    }

    public boolean tooSoon(MobilityMove next, long gameTime, MobilityTuning tuning, int slack) {
        if (lastMove == null || perfectStep && lastMove == MobilityMove.DASH && next == MobilityMove.DASH) return false;
        return gameTime - lastMoveTime < Math.max(0, tuning.minGap(lastMove, next) - slack);
    }

    /**
     * True if a dash started on the ground now would come less than groundDashCooldownTicks
     * (minus slack, never below 0) after the last dash of either kind.
     */
    public boolean groundDashTooSoon(long gameTime, MobilityTuning tuning, int slack) {
        if (!hasDash || perfectStep || dashRested) return false;
        return gameTime - dashStart < Math.max(0, tuning.groundDashCooldownTicks() - slack);
    }

    private void waitsAfter(Stance stance, long gameTime) { stanceFrom = gameTime + StanceRules.of(stance).waitTicks(); }

    /** The same for a roll or a slide, which waits for the one before it whatever came in between. */
    public boolean stanceTooSoon(long gameTime, int slack) { return gameTime + slack < stanceFrom; }

    /** With the new core, the last move holds nothing back: a dash may come right out of a plunge. */
    public void rested() { lastMove = null; }

    public boolean invulnerableAt(long gameTime) {
        return hasDash && dashStart <= gameTime && gameTime <= dashStart + dashIFrames;
    }

    /** Game time of the last accepted dash, or {@link Long#MIN_VALUE} if there was none. */
    public long lastDashStart() { return hasDash ? dashStart : Long.MIN_VALUE; }

    /** True while the push of the last dash is still moving the player. */
    public boolean dashPushActive(long gameTime, MobilityTuning tuning) {
        return hasDash && dashStart <= gameTime && gameTime < dashStart + tuning.dashTicks();
    }

    /** With the new core, the last dash was a {@link PerfectStep}: another may follow at once. */
    public void steppedPerfectly() { perfectStep = hasDash; }

    /** Closes what is left of the i-frame window, from {@code gameTime} on. The dash cooldown stays. */
    public void endIFrames(long gameTime) {
        if (invulnerableAt(gameTime)) {
            dashIFrames = (int) (gameTime - dashStart - 1);
        }
    }

    /**
     * Merges the server's charge counts into ours if the rejection belongs to the current flight.
     * Uses the maximum, never a plain copy: copying would give a charge back for any rejection
     * other than NO_CHARGES, and for a reply that arrives after a newer prediction. A rejection
     * must never refund a move.
     */
    public boolean applyRejection(int flight, int airJumpsUsed, int airDashesUsed, int wallJumpsUsed) {
        if (flight != this.flight) return false;
        this.airJumpsUsed = Math.max(this.airJumpsUsed, airJumpsUsed);
        this.airDashesUsed = Math.max(this.airDashesUsed, airDashesUsed);
        this.wallJumpsUsed = Math.max(this.wallJumpsUsed, wallJumpsUsed);
        return true;
    }
}
