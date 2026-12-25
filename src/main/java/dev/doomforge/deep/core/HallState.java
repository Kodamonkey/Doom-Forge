package dev.doomforge.deep.core;

/**
 * The life of the hall, from the first footsteps to the last. Nothing of it is saved: whoever comes back to a hall
 * that nobody was looking after finds it as if nobody had ever fought there.
 */
public final class HallState {
    public enum Now {
        /** Nobody is there. */
        EMPTY,
        /** He hammers at his anvil and the light to go back waits. */
        WAITING,
        /** There is no way back but winning or falling. */
        FIGHT,
        /** He has fallen: the ending, and then the light again. */
        ENDING
    }

    public enum Order {
        NOTHING,
        /** Build the hall again and put him at his anvil. */
        PREPARE,
        /** The light goes out. */
        CLOSE,
        /** Clear everything away. */
        CLEAR
    }

    /** Ticks without anybody alive until the fight is given up: a lone tick between two places is not leaving. */
    private static final int GIVE_UP = 20;

    private Now now = Now.EMPTY;
    private int alone;

    public Now now() { return now; }

    /**
     * Somebody is fighting there, or watching the end: nobody else goes down. Whoever stays after it keeps nobody out.
     *
     * @param ending ticks since he fell
     */
    public boolean busy(int ending) {
        return now == Now.FIGHT || now == Now.ENDING && ending <= EndingScript.OVER;
    }

    /** Somebody comes down when the end has been told: everything begins again. */
    public void again() {
        if (now == Now.ENDING) now = Now.EMPTY;
    }

    /** He fell to a player's hand. */
    public void won() { now = Now.ENDING; }

    /**
     * @param people    somebody alive is there, playing or watching from creative
     * @param fighters  somebody he could fight is there
     * @param smith     he is there, asleep or not
     * @param awake     he has been woken
     */
    public Order tick(boolean people, boolean fighters, boolean smith, boolean awake) {
        if (!people) {
            if (now == Now.EMPTY) return Order.NOTHING;
            if (++alone < GIVE_UP) return Order.NOTHING;
            alone = 0;
            now = Now.EMPTY;
            return Order.CLEAR;
        }
        switch (now) {
            case EMPTY -> {
                alone = 0;
                now = Now.WAITING;
                return Order.PREPARE;
            }
            case WAITING -> {
                alone = 0;
                if (!smith) return Order.PREPARE;
                if (awake) {
                    now = Now.FIGHT;
                    return Order.CLOSE;
                }
            }
            case FIGHT -> {
                alone = fighters && smith ? 0 : alone + 1;
                if (alone >= GIVE_UP) {
                    alone = 0;
                    now = Now.WAITING;
                    return Order.PREPARE;
                }
            }
            case ENDING -> alone = 0;
        }
        return Order.NOTHING;
    }
}
