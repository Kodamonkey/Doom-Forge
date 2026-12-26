package dev.doomforge.combat.core.twinblades;

import dev.doomforge.sorcery.core.Vec;

/** Where the counter leaves the player: behind the enemy, or in front of it if there is no room there. */
public final class CounterStep {
    /** Between the two bodies. */
    private static final double GAP = 0.5;
    /** Degrees to each side of straight behind, in the order they are tried. All of them are still its back. */
    private static final int[] TURNS = {0, 30, -30, 60, -60};
    private static final int[] STEPS = {0, 1, -1};

    private CounterStep() {}

    /** What the world says of a place. Points are where the feet go. */
    public interface Room {
        /** The body fits, and there is floor no further than one block below. */
        boolean fits(Vec feet);

        /** No wall between the two. */
        boolean clear(Vec from, Vec to);
    }

    /** @param behind false if the player stays in front: the cut lands all the same */
    public record Landing(Vec at, boolean behind) {}

    /**
     * @param player     feet of the player
     * @param foe        feet of the enemy
     * @param playerHalf half the width of the player
     * @param foeHalf    half the width of the enemy
     */
    public static Landing land(Vec player, Vec foe, double playerHalf, double foeHalf, Room room) {
        Vec way = foe.subtract(player).horizontal();
        Vec ahead = way.normalized();
        if (ahead.equals(Vec.ZERO)) return new Landing(player, false);
        double apart = playerHalf + foeHalf + GAP;
        for (int turn : TURNS) {
            Vec beyond = foe.plus(turned(ahead, turn).scale(apart));
            for (int step : STEPS) {
                Vec at = beyond.plus(new Vec(0, step, 0));
                if (free(foe, at, room)) return new Landing(at, true);
            }
            Vec under = new Vec(beyond.x(), player.y(), beyond.z()); // The enemy may be in the air.
            if (free(foe, under, room)) return new Landing(under, true);
        }
        if (way.length() > apart) {
            Vec before = player.plus(ahead.scale(way.length() - apart));
            for (int step : STEPS) {
                Vec at = before.plus(new Vec(0, step, 0));
                if (free(player, at, room)) return new Landing(at, false);
            }
        }
        return new Landing(player, false);
    }

    private static boolean free(Vec from, Vec at, Room room) { return room.fits(at) && room.clear(from, at); }

    /** What to move on this tick to be there in so many, this one included. */
    public static Vec stride(Vec from, Vec to, int ticksLeft) {
        return ticksLeft <= 0 ? Vec.ZERO : to.subtract(from).scale(1.0 / ticksLeft);
    }

    private static Vec turned(Vec way, double degrees) {
        double angle = Math.toRadians(degrees);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec(way.x() * cos - way.z() * sin, 0, way.x() * sin + way.z() * cos);
    }
}
