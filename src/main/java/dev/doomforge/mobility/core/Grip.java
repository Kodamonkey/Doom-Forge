package dev.doomforge.mobility.core;

import dev.doomforge.mobility.core.StanceRules.Upkeep;

/** The edge that the hands hold, for how long, and when they may hold the same one again. */
public final class Grip {
    /** Ticks away from it, and besides the ground or another wall in between. */
    static final int AGAIN_TICKS = 10;

    private Ledge ledge;
    private boolean holding;
    private long leftAt;
    private boolean touched = true;
    private int fightTicks;
    private int foughtFor;

    Grip() {}

    void take(Ledge ledge) {
        this.ledge = ledge;
        holding = true;
        touched = false;
        fightTicks = 0;
    }

    /** The edge, or null if the hands hold none. */
    public Ledge held() { return holding ? ledge : null; }

    /** The last one, held or not, or null. */
    public Ledge last() { return ledge; }

    public void letGo(long gameTime) {
        if (holding) {
            holding = false;
            leftAt = gameTime;
        }
    }

    /** The ground. */
    void touched() { touched = true; }

    /** A wall: its own is no rest. */
    void touched(Wall wall) { touched |= ledge == null || !ledge.wall().equals(wall); }

    /** Whether it is the last one, too soon. */
    boolean tooSoon(Ledge next, long gameTime, int slack) {
        return next.same(ledge) && !(touched && gameTime - leftAt >= AGAIN_TICKS - slack);
    }

    /** Every tick, hanging or not: whether somebody fights the player. */
    public void fought(boolean fight) { foughtFor = fight ? foughtFor + 1 : 0; }

    /** Ticks in a row that somebody has. */
    public int foughtFor() { return foughtFor; }

    /**
     * Once per tick of hanging.
     *
     * @param fight somebody fights the player
     * @param slack ticks that this side may count more than the player's own
     * @return false when they cannot hang any longer
     */
    public boolean lasts(boolean fight, int slack) {
        Upkeep upkeep = StanceRules.of(Stance.LEDGE).upkeep();
        if (fight) fightTicks++;
        return fightTicks <= upkeep.fightTicks() + slack;
    }
}
