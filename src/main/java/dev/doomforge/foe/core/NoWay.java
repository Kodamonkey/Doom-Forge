package dev.doomforge.foe.core;

/** Notices that a monster whose turn it is cannot get to the player: up a pillar, across a moat. */
public final class NoWay {
    /** Longer than Minecraft's goal takes to look for the way again. */
    static final int IDLE_TICKS = 25;

    private int idle;

    /**
     * Call it on every tick of its turn.
     *
     * @param walking it follows a path now
     * @param reaches that path gets to the player
     * @param near    its blow would reach them from here
     * @return whether there is no way
     */
    public boolean tick(boolean walking, boolean reaches, boolean near) {
        if (near || walking) {
            idle = 0;
            return !near && !reaches;
        }
        return ++idle > IDLE_TICKS;
    }
}
