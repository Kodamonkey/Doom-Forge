package dev.doomforge.candle.core;

import dev.doomforge.combat.core.Toll;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.rival.core.PostureTuning;

/** When the sergeant rings its bell and when it sends an arrow after somebody. */
public final class SergeantMind {
    /** Ticks of fight before it calls for anybody. */
    public static final int RINGS_AFTER = 40;
    /** How many come. */
    public static final int CALLS = 3;
    private static final double ROOM = 5;
    public static final double FARTHEST = 11;
    private static final double WOUNDED = 0.6;
    private static final int TRIES_AGAIN = 100;
    private static final int ORDERS_EVERY = 100;

    private boolean rung;
    private long bellAt = Long.MIN_VALUE;
    private long orderAt = Long.MIN_VALUE;

    /**
     * @param fighting ticks since the fight began
     * @param health   the share it has left
     */
    public boolean rings(long fighting, double distance, double health, long now) {
        return !rung && now >= bellAt && fighting >= RINGS_AFTER && distance <= FARTHEST && (distance >= ROOM || health <= WOUNDED);
    }

    /** It has been heard: there is no second one. */
    public void rang() { rung = true; }

    public boolean hasRung() { return rung; }

    /** Somebody has hit it meanwhile. */
    public void bellCut(long now) { bellAt = now + TRIES_AGAIN; }

    /**
     * What a player's blow takes from its posture. It has no guard to stop anything with.
     *
     * @param own what the strike says itself, or null
     */
    public static float toll(BlowKind kind, Toll own, PostureTuning t) {
        if (own != null) return own.bare();
        return switch (kind) {
            case CRITICAL -> t.critical();
            case REPULSION -> t.repulsion();
            case BOLT -> t.bolt();
            case CHARGED_BOLT, PLUNGE, ARCANE_CUT -> t.chargedBolt();
            case CONVERGENCE -> t.convergence();
            case COMBO, DASH_HIT, ROLL_HIT, FORM, SECOND_EDGE -> t.hit() / 2;
        };
    }

    /** @param high whoever it fights is where it cannot get to */
    public boolean orders(boolean high, long now) { return high && now >= orderAt; }

    public void ordered(long now) { orderAt = now + ORDERS_EVERY; }
}
