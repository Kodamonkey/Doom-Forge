package dev.doomforge.ruin.core;

/**
 * One way of leaving the ground, for {@link Climb}.
 *
 * @param up       half blocks from floor to floor that it rises
 * @param farthest from middle to middle of the two cells
 * @param cost     stamina of it in a fight
 * @param hands    whether it ends with the hands on the edge of the floor it reaches, or on something low in the way
 * @param wall     whether it needs a wall to push off
 */
record Leap(int up, double farthest, float cost, Hands hands, boolean wall) {
    enum Hands {
        /** Only the feet. */
        NONE,
        /** The last of it is climbed: the floor may be smooth, and then it cannot. */
        EDGE,
        /** Over something low, on the run: no veil stops that. */
        LOW
    }

    /** From middle to middle a running jump lands 4 blocks away on the same height and a little over 3 one block up. */
    static final Leap PLAIN = new Leap(2, 3.65, 0, Hands.NONE, false);
}
