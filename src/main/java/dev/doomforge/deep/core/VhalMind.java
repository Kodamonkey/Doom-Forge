package dev.doomforge.deep.core;

import dev.doomforge.foe.core.Attack;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * What the last smith does next. It sees only what a person in his place would see, gets its luck from outside and
 * knows nothing of the game, so that whole fights are played in the tests.
 */
public final class VhalMind {
    /** Everything he can start. */
    public enum Move { ANVIL, SWEEP, SLAG, CHARGE, SHOVE, CHAIN, THRUST, STEP, JUDGEMENT }

    /** What his legs do while he starts nothing. */
    public enum Walk { STAND, CLOSE_IN, CIRCLE, BACK }

    /**
     * What he sees of whom he is after, on one tick.
     *
     * @param distance  between centres, along the floor
     * @param swinging  a blow of the player began just now
     * @param drinking  they drink or eat
     * @param inFront   he has them in front
     * @param free      he may start an attack now
     * @param untilFire ticks until a third of the hall catches fire, or -1
     * @param judge     the time of the Judgement has come
     * @param barred    his anvil is in the way of his feet
     */
    public record Sight(double distance, boolean swinging, boolean drinking, boolean inFront, boolean free,
            int untilFire, boolean judge, boolean barred) {}

    /** @param attack what to start now, or null */
    public record Order(Walk walk, Move move, Attack attack, boolean guard) {}

    /** Ticks that keep an impact that must be dodged away from the moment in which the floor bursts. */
    public static final int FIRE_CLEARANCE = 12;
    private static final double MELEE = 4.6;
    /** So far they do not count as fighting him, and he goes for them. */
    private static final double FAR = 6.5;
    private static final int PATIENCE = 50;
    private static final double GUARD_CHANCE = 0.45;
    private static final int GUARD_TICKS = 26;
    private static final int GUARD_REST = 60;
    private static final int GUARD_STOPS = 3;

    private record Option(Move move, double from, double to, double weight, int cooldown) {}

    private static final Map<VhalPhase, List<Option>> OPTIONS = new EnumMap<>(Map.of(
            VhalPhase.HAMMER, List.of(
                    new Option(Move.ANVIL, 0, MELEE, 5, 0),
                    new Option(Move.SWEEP, 0, MELEE, 4, 0),
                    new Option(Move.SLAG, 5, 40, 5, 150),
                    new Option(Move.CHARGE, 6, 12, 5, 180)),
            VhalPhase.LIT_FORGE, List.of(
                    new Option(Move.ANVIL, 0, MELEE, 5, 0),
                    new Option(Move.SWEEP, 0, MELEE, 5, 0),
                    new Option(Move.SLAG, 4, 40, 5, 130),
                    new Option(Move.CHARGE, 5, 12, 5, 150)),
            VhalPhase.LAST_BLADE, List.of(
                    new Option(Move.CHAIN, 0, MELEE + 0.2, 8, 0),
                    new Option(Move.STEP, 2, 7, 4, 110),
                    new Option(Move.THRUST, 6, 11.5, 6, 70))));

    private final VhalBlows blows;
    private final RandomGenerator dice;
    private final Map<Move, Integer> ready = new EnumMap<>(Move.class);
    private int now;
    /** Until when he lets them breathe after an attack. */
    private int pauseUntil;
    private int farSince = -1;
    private Move last;
    private int repeated;
    private int lastChain = -1;
    private int guardUntil;
    private int guardReadyAt;
    private int stopped;
    private boolean answer;
    private boolean swung;
    private int way = 1;
    private int wayUntil;

    public VhalMind(VhalBlows blows, RandomGenerator dice) {
        this.blows = blows;
        this.dice = dice;
    }

    /** Forgets everything but who he is. */
    public void reset() {
        ready.clear();
        last = null;
        repeated = 0;
        farSince = -1;
        guardUntil = 0;
        stopped = 0;
        answer = false;
        pauseUntil = now;
    }

    /** Which way round he circles: 1 or -1. */
    public int way() { return way; }

    public boolean guarding() { return now < guardUntil; }

    /** A blow has bounced off his guard. After some of them he answers. */
    public void onGuarded() {
        if (++stopped >= GUARD_STOPS) {
            stopped = 0;
            answer = true;
            guardUntil = 0;
        }
    }

    /** His attack is over or was cut. */
    public void onAttackOver(VhalPhase phase, boolean cut) {
        pauseUntil = now + (cut ? 6 : pause(phase));
        stopped = 0;
    }

    private int pause(VhalPhase phase) {
        return switch (phase) {
            case HAMMER -> 14 + dice.nextInt(16);
            case LIT_FORGE -> 10 + dice.nextInt(14);
            case LAST_BLADE -> 8 + dice.nextInt(16);
        };
    }

    /** Once per tick while he fights. */
    public Order think(VhalPhase phase, Sight sight) {
        now++;
        farSince = sight.distance() < FAR ? -1 : farSince < 0 ? now : farSince;
        if (now >= wayUntil) {
            way = dice.nextBoolean() ? 1 : -1;
            wayUntil = now + 40 + dice.nextInt(60);
        }
        boolean begins = sight.swinging() && !swung;
        swung = sight.swinging();
        if (!sight.free()) {
            guardUntil = 0;
            return new Order(Walk.STAND, null, null, false);
        }
        if (sight.judge()) {
            Attack judgement = blows.judgement();
            return fits(judgement, sight) ? start(Move.JUDGEMENT, 0, judgement) : walk(sight);
        }
        if (phase == VhalPhase.LAST_BLADE && begins && sight.distance() < MELEE && sight.inFront()
                && now >= guardReadyAt && !guarding() && !answer) {
            guardReadyAt = now + GUARD_REST;
            if (dice.nextDouble() < GUARD_CHANCE) {
                guardUntil = now + GUARD_TICKS;
                stopped = 0;
            }
        }
        if (guarding()) {
            return new Order(Walk.STAND, null, null, true);
        }
        if (sight.drinking() && sight.distance() < 5 && isReady(Move.SHOVE)) {
            return sight.distance() < 3.8 ? start(Move.SHOVE, 100, blows.shove()) : new Order(Walk.CLOSE_IN, null, null, false);
        }
        boolean waited = farSince >= 0 && now - farSince > PATIENCE;
        if (now >= pauseUntil || answer || waited) {
            Order order = choose(phase, sight, waited);
            if (order != null) {
                answer = false;
                return order;
            }
        }
        return walk(sight);
    }

    private static boolean runs(Move move) { return move == Move.CHARGE || move == Move.THRUST || move == Move.STEP; }

    private Order choose(VhalPhase phase, Sight sight, boolean waited) {
        List<Option> open = new ArrayList<>();
        double total = 0;
        for (Option o : OPTIONS.get(phase)) {
            boolean tired = last == o.move && repeated >= 2 && phase != VhalPhase.LAST_BLADE;
            if (sight.barred() && runs(o.move)) continue;
            if (sight.distance() >= o.from && sight.distance() <= o.to && !tired && (isReady(o.move) || waited && o.move != last)) {
                open.add(o);
                total += o.weight;
            }
        }
        double pick = dice.nextDouble() * total;
        for (Option o : open) {
            pick -= o.weight;
            if (pick < 0) {
                Attack attack = attack(o.move, sight.distance());
                return fits(attack, sight) ? start(o.move, o.cooldown, attack) : null;
            }
        }
        return null;
    }

    private Attack attack(Move move, double distance) {
        return switch (move) {
            case ANVIL -> blows.anvil();
            case SWEEP -> blows.sweep();
            case SLAG -> blows.slag();
            case CHARGE -> blows.charge();
            case SHOVE -> blows.shove();
            case CHAIN -> chain();
            case THRUST -> blows.thrust();
            case STEP -> blows.step(distance);
            case JUDGEMENT -> blows.judgement();
        };
    }

    /** Never the same one twice in a row. */
    private Attack chain() {
        List<Attack> all = blows.chains();
        int next = dice.nextInt(all.size() - (lastChain < 0 ? 0 : 1));
        lastChain = lastChain >= 0 && next >= lastChain ? next + 1 : next;
        return all.get(lastChain);
    }

    /** Nothing that has to be dodged lands while the floor bursts under somebody who is on their way out of it. */
    private static boolean fits(Attack attack, Sight sight) {
        if (sight.untilFire() < 0) return true;
        return attack.lastImpact() + FIRE_CLEARANCE <= sight.untilFire()
                || attack.firstImpact() - FIRE_CLEARANCE >= sight.untilFire();
    }

    private Order start(Move move, int cooldown, Attack attack) {
        // This clock stands still while he strikes, so it counts from the end of the attack.
        ready.put(move, now + cooldown);
        repeated = move == last ? repeated + 1 : 1;
        last = move;
        farSince = farSince < 0 ? -1 : now;
        return new Order(Walk.STAND, move, attack, false);
    }

    private boolean isReady(Move move) { return now >= ready.getOrDefault(move, 0); }

    private Order walk(Sight sight) {
        Walk walk = sight.distance() > MELEE - 0.6 ? Walk.CLOSE_IN
                : now < pauseUntil && sight.distance() < 2 ? Walk.BACK
                : now < pauseUntil && sight.distance() < MELEE - 1 ? Walk.CIRCLE : Walk.CLOSE_IN;
        return new Order(walk, null, null, false);
    }
}
