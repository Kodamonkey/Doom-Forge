package dev.doomforge.combat.core;

/**
 * The strikes that a player gives in one flight, with the new core: two, and a slam that ends them. They leave the combo
 * on the ground as it was, and a flight that has given one has no plunge. One per player and per side.
 */
public final class AirString {
    /** A step down, or a stair, is no flight. */
    private static final int STEP_TICKS = 5;
    /** Blocks per tick upwards that each strike leaves whoever gives it and whoever gets it with. */
    private static final double[] LIFTS = {0.20, 0.18};
    /** How fast the slam takes the player down at least, and whoever it finds in the air. */
    public static final double SLAM_FALL = 0.6;
    public static final double THROWN_FALL = 0.9;
    /** How long the button has to stay down to mean the slam. */
    public static final int HOLD_TICKS = 4;
    /** Blocks further up and down that the blades of the air get to. */
    public static final double TALLER = 1;

    private int given;
    private boolean slammed;

    /**
     * Whether somebody off the ground is in the air for their strikes.
     *
     * @param jumped they are there because they jumped
     * @param slack  ticks in favour of being so: the other side may count that many more, or fewer if below 0
     */
    public static boolean flies(boolean jumped, int airTicks, int slack) { return jumped || airTicks > STEP_TICKS - slack; }

    /** How fast somebody who was going up at {@code speed} goes after the strike in this place. */
    public static double lift(int place, double speed) { return Math.max(speed, LIFTS[Math.clamp(place, 0, LIFTS.length - 1)]); }

    void gave(Move move) {
        if (move == Move.AIR) given++;
        if (move == Move.SLAM) slammed = true;
    }

    /** That strike was another one all along. */
    void corrected(Move was, Move is, int place) {
        if (was == Move.AIR) given = Math.max(0, given - 1);
        if (was == Move.SLAM) slammed = false;
        if (is == Move.AIR) given = place;
        gave(is);
    }

    void landed() {
        given = 0;
        slammed = false;
    }

    /** Which of its strikes comes now, from 0. */
    int next() { return given; }

    /** This flight has given some strike of its own. */
    public boolean struck() { return given > 0 || slammed; }

    /** What the choice of the next strike needs to know of the flight. */
    public void read(StrikeChoice.Facts facts, boolean flies, MoveTable table) {
        facts.airborne = flies && !slammed;
        facts.airStruck = struck();
        facts.airSpent = given >= table.count(Move.AIR);
    }
}
