package dev.doomforge.combat.core.sim;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.rival.core.Stance;

/**
 * Players who look for a way around the rules. The first ones never look at what the rival does: whatever they win is
 * won for nothing. The others see as well as the reader, and do a single thing.
 */
public final class Trick {
    private Trick() {}

    // Without looking.

    /** The masher that listens to the beat, {@code misses} times out of a hundred without catching it. */
    public static Style beatMasher(int misses) {
        return new Style() {
            private long hit = -1;
            private long clickAt;

            @Override
            public void act(PlayerSim p) {
                p.walk(p.distance() > 1.6 ? 1 : 0, 0);
                if (p.distance() < 4) beat(p);
            }

            private void beat(PlayerSim p) {
                if (!p.hands.combo.active() || !p.hands.combo.spec().hasBeat()) {
                    p.hands.attack(true);
                    return;
                }
                if (p.hands.combo.hitStart() != hit) {
                    hit = p.hands.combo.hitStart();
                    int from = p.hands.combo.spec().beatFrom();
                    clickAt = hit + (p.random.nextInt(100) < misses ? 1 : from + p.random.nextInt(p.hands.combo.spec().link() - from + 1));
                }
                if (p.now >= clickAt) p.hands.attack(true);
            }
        };
    }

    /** Presses attack and dash as soon as each comes back, always round the same side. */
    public static Style dashMasher(double ahead, double aside) {
        return p -> {
            p.walk(p.distance() > 1.6 ? 1 : 0, 0);
            if (p.distance() < 4) {
                if (p.hands.dashIn() == 0 && p.hands.breath.covers(p.hands.dashCost()) && settled(p)) p.dash(ahead, aside);
                p.hands.attack(true);
            }
        };
    }

    /** The same with the roll, every {@code every} ticks. */
    public static Style rollMasher(double ahead, double aside, int every) {
        return new Style() {
            private long rolled = -100;

            @Override
            public void act(PlayerSim p) {
                p.walk(p.distance() > 1.6 ? 1 : 0, 0);
                if (p.distance() >= 4) return;
                if (p.now - rolled >= every && settled(p) && p.roll(ahead, aside)) rolled = p.now;
                p.hands.attack(true);
            }
        };
    }

    /** Its strike has already been made: moving cuts only the rest of it. */
    private static boolean settled(PlayerSim p) { return !p.hands.combo.active() || p.hands.combo.landed(); }

    /** Runs round it at this distance with the attack button down, turning the look no quicker than this. */
    public static Style orbiter(double near, double turn) {
        return p -> {
            p.turnsUpTo(turn);
            double d = p.distance();
            p.walk(d > near + 0.6 ? 1 : d > near ? 0.3 : 0.12, 1);
            if (d < 4) p.hands.attack(true);
        };
    }

    /** Taps the guard every {@code every} ticks, whatever comes, and strikes in between. */
    public static Style tapper(int every, int held) {
        return new Style() {
            private long tapped = -100;

            @Override
            public void act(PlayerSim p) {
                p.walk(p.distance() > 1.6 ? 1 : 0, 0);
                if (p.distance() >= 4) return;
                if (p.now - tapped >= every) {
                    p.hands.raiseGuard();
                    tapped = p.now;
                } else if (p.hands.guardHeld()) {
                    if (p.now - tapped >= held || p.staggered()) p.hands.lowerGuard();
                } else {
                    p.hands.attack(true);
                }
            }
        };
    }

    // Looking.

    /** How long it takes to understand what it sees: the reader's. */
    private abstract static class Looker implements Style {
        private Blow seen;
        private int index = -1;
        private long knowsAt;
        private boolean misses;
        private long restSeen;

        /** Ticks until the blow that it has understood, or -1. */
        final int left(PlayerSim p) {
            Blow blow = p.blow();
            if (blow == null || !p.warned()) {
                if (blow == null) seen = null;
                return -1;
            }
            if (blow != seen || p.cycle.index() != index) {
                seen = blow;
                index = p.cycle.index();
                knowsAt = p.now + 5 + p.random.nextInt(3);
                misses = p.random.nextInt(6) == 0;
            }
            return misses || p.now < knowsAt ? -1 : blow.windup() - p.cycle.elapsed() - 1;
        }

        /** It has seen that the rival is open. */
        final boolean open(PlayerSim p) {
            boolean open = p.staggered() && p.staggeredUntil - p.now > 3 || p.resting();
            restSeen = open ? restSeen == 0 ? p.now + 3 : restSeen : 0;
            return open && p.now >= restSeen;
        }
    }

    /** Never lets the guard down but to strike when the rival rests. */
    public static Style turtle() {
        return new Looker() {
            @Override
            public void act(PlayerSim p) {
                left(p);
                boolean open = open(p);
                p.walk(p.distance() > (open ? 2 : 2.8) ? 1 : 0, 0);
                if (open) {
                    p.hands.lowerGuard();
                    if (p.distance() < 3) p.hands.attack(true);
                } else if (p.distance() < 4.5) {
                    p.hands.raiseGuard();
                }
            }
        };
    }

    /** Rolls out of every blow, the ones that pass high and the ones that do not, and strikes without waiting. */
    public static Style roller(double ahead, double early, boolean presses) {
        return new Looker() {
            private long rolled = -100;
            private long at = -1;
            private Blow answers;

            @Override
            public void act(PlayerSim p) {
                int left = left(p);
                boolean open = open(p);
                if (left >= 0 && answers != p.blow()) {
                    answers = p.blow();
                    at = Math.max(p.now, Math.round(p.now + left - early - 1.3 * p.random.nextGaussian()));
                }
                if (left >= 0 && at >= 0) {
                    p.walk(0, 1);
                    if (p.now >= at && p.roll(ahead, 1)) {
                        at = -1;
                        rolled = p.now;
                    }
                    return;
                }
                if (p.now - rolled < 6) {
                    if (p.now - rolled >= 3 && open) p.hands.attack(true);
                    return;
                }
                p.walk(p.distance() > 1.6 ? 1 : 0, 0);
                if (p.distance() < 3 && (presses || open)) p.hands.attack(true);
            }
        };
    }

    /** Strikes all the time and only walks round it, close, when a blow comes. */
    public static Style circler(double turn) {
        return new Looker() {
            @Override
            public void act(PlayerSim p) {
                p.turnsUpTo(turn);
                boolean comes = left(p) >= 0;
                p.walk(p.distance() > 1.3 ? 1 : 0.12, comes ? 1 : 0);
                if (p.distance() < 3 && p.mind.stance() != Stance.GUARD) p.hands.attack(true);
            }
        };
    }

    /**
     * Offers itself, walks back from the blow without turning round, or dashes back if {@code dashes}, and comes in to
     * strike when it rests.
     */
    public static Style baiter(boolean dashes) {
        return new Looker() {
            @Override
            public void act(PlayerSim p) {
                int left = left(p);
                boolean open = open(p);
                if (open) {
                    p.walk(p.distance() > 2 ? 1 : 0, 0);
                    if (p.distance() > 3.6 && p.hands.dashIn() == 0 && dashes) p.dash(1, 0);
                    if (p.distance() < 4.2) p.hands.attack(true);
                } else if (left >= 0) {
                    p.walk(-1, 0);
                    if (dashes && left <= 4 && p.distance() < 4.5 && p.hands.dashIn() == 0) p.dash(-1, 0);
                } else {
                    p.walk(p.distance() > 3.7 ? 1 : p.distance() < 3.4 ? -1 : 0, 0.5);
                }
            }
        };
    }

    /** Runs from it and turns round only to let go of a full bolt; {@code turn} ticks without a step each time. */
    public static Style caster(int turn) {
        return new Style() {
            private long turnsUntil = -1;

            @Override
            public void act(PlayerSim p) {
                p.bolts.charge();
                if (turnsUntil >= 0) {
                    if (p.now == turnsUntil - turn / 2) p.bolts.release();
                    if (p.now >= turnsUntil) turnsUntil = -1;
                    return;
                }
                if (p.bolts.full() && p.distance() > 4 + 0.24 * turn) {
                    turnsUntil = p.now + turn;
                    return;
                }
                if (p.distance() < 12) p.flee();
            }
        };
    }
}
