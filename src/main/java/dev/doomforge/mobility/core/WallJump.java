package dev.doomforge.mobility.core;

import java.util.List;

/** Which wall to jump off, and how the player leaves it. */
public final class WallJump {
    private WallJump() {}

    /**
     * The wall the player goes or looks at most, leaving out the one of the last wall jump while there is
     * another. Null if there is none.
     *
     * @param wish where the player pushes towards, or looks if no key is held
     */
    public static Wall pick(List<Wall> walls, Wall last, Dir wish) {
        Wall best = null;
        for (Wall wall : walls) {
            if (best == null || best.equals(last) || !wall.equals(last) && wall.away(wish) < best.away(wish)) {
                best = wall;
            }
        }
        return best;
    }

    /** Horizontal velocity after the jump: out of the wall, keeping whatever speed there was along it. */
    public static Dir launch(double vx, double vz, Wall wall, double push) {
        double out = Math.max(push, wall.away(new Dir(vx, vz)));
        return new Dir(wall.nx() == 0 ? vx : wall.nx() * out, wall.nz() == 0 ? vz : wall.nz() * out);
    }

    /**
     * What is left of the player's input just after the jump: all but the part that goes back into the wall.
     * Whoever jumps off a wall is usually still holding the key that took them there.
     */
    public static Dir steer(Dir input, Wall wall) {
        if (wall.away(input) >= 0) return input;
        return new Dir(wall.nx() == 0 ? input.x() : 0, wall.nz() == 0 ? input.z() : 0);
    }
}
