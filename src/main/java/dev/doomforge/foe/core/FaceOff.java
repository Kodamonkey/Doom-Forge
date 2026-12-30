package dev.doomforge.foe.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * A duel of one blow (enemies design, 4). Whoever stands still in front of an enemy with the guard up offers it; the enemy
 * comes, pretends once or twice and strikes once. One of these per enemy; {@link #tick} on every tick of its life.
 */
public final class FaceOff {
    public static final double NEAREST = 4;
    public static final double FARTHEST = 8;
    /** Ticks of standing there after which it accepts. */
    public static final int ACCEPTED = 20;
    /** From this one on it comes no closer. */
    private static final int HOLDS_FROM = 5;
    public static final double STRIKES_FROM = 2.4;
    /** Blocks per tick at which it comes. */
    public static final double PACE = 0.09;
    public static final int GIVES_UP = 160;
    public static final int FEINT = 8;
    public static final int GAP_LEAST = 6;
    public static final int GAP_MOST = 14;
    public static final int WARNING = 14;
    /** The common ones so near step back for so long when somebody wins one. */
    public static final double AROUND = 8;
    public static final int STEPS_BACK = 20;

    /** Somebody who may take one. */
    public interface Taker {
        boolean facesOff();
    }

    public enum State {
        NONE,
        /** They stand there: it may come to something. */
        LOOKING,
        /** It has accepted and comes. */
        WALKING,
        STRIKING,
        WON,
        /** It has struck, and nobody turned it back. */
        LOST,
        CANCELLED
    }

    /**
     * What there is of it on this tick.
     *
     * @param sees      it sees them and knows that they are there
     * @param guard     their guard is up, or there is none in this world
     * @param still     they have not left their place
     * @param quiet     nobody else's blow is under way
     * @param busy      it is making its attack
     * @param guardless there is no guard in this world: they step out of the blow instead
     */
    public record Facts(double distance, boolean sees, boolean guard, boolean still, boolean quiet, boolean busy, boolean guardless) {
        private boolean offers() {
            return sees && guard && still && quiet && distance >= NEAREST - SLACK && distance <= FARTHEST + SLACK;
        }
    }

    private static final double SLACK = 1e-3;

    private State state = State.NONE;
    private int ticks;
    private boolean spoiled;
    /** Its attack has begun. */
    private boolean struck;

    public static boolean accepts(Object enemy) { return enemy instanceof Taker taker && taker.facesOff(); }

    /** Its feints, so many ticks apart, and its blow. @param random a number from 0 to one less than what it is given */
    public static Attack attack(Blow blow, String feint, IntUnaryOperator random) {
        List<Blow> blows = new ArrayList<>();
        for (int i = 0, feints = 1 + random.applyAsInt(2); i < feints; i++) {
            blows.add(Blow.feint(feint, FEINT).rest(GAP_LEAST + random.applyAsInt(GAP_MOST - GAP_LEAST + 1)));
        }
        blows.add(blow);
        return new Attack(blows);
    }

    public State state() { return state; }

    /** It has been accepted and is not over. */
    public boolean on() { return state == State.WALKING || state == State.STRIKING; }

    /** It stands and waits for what they do. */
    public boolean holds() { return on() || state == State.LOOKING && ticks >= HOLDS_FROM; }

    public State tick(Facts now) {
        switch (state) {
            case WALKING -> {
                if (over(now)) return state;
                if (now.distance() <= STRIKES_FROM) state = State.STRIKING;
            }
            case STRIKING -> {
                if (!now.busy() && struck) return end(State.LOST, true);
                struck |= now.busy();
                over(now);
            }
            default -> {
                boolean offers = !spoiled && now.offers();
                ticks = offers ? ticks + 1 : 0;
                state = !offers ? State.NONE : ticks < ACCEPTED ? State.LOOKING : State.WALKING;
                if (state == State.WALKING) {
                    ticks = 0;
                    struck = false;
                }
            }
        }
        return state;
    }

    /** Whether they have left it, or it has gone on for too long. */
    private boolean over(Facts now) {
        boolean answering = state == State.STRIKING && now.guardless();
        boolean late = ++ticks > GIVES_UP;
        if (!late && (now.still() || answering)) return false;
        end(State.CANCELLED, late); // It cannot get there, and another would only keep everybody else away.
        return true;
    }

    private State end(State how, boolean spoils) {
        state = how;
        ticks = 0;
        spoiled |= spoils;
        return state;
    }

    /** They turned its blow back, or stepped out of it at the last moment. @param counts whether that is an answer here */
    public void answered(boolean counts) {
        if (state == State.STRIKING && counts) end(State.WON, true);
    }

    /** Its blow has come and gone, whether it hurt them or their guard was still up. */
    public void landed() {
        if (state == State.STRIKING) end(State.LOST, true);
    }

    /** Somebody has hurt it. */
    public void wounded() {
        if (on()) state = State.CANCELLED;
        spoiled = true;
    }

    /** One of the two has struck: there is no offering it any more. */
    public void spoil() { spoiled = true; }

    /** That fight is forgotten. */
    public void forget() {
        if (!on()) spoiled = false;
    }
}
