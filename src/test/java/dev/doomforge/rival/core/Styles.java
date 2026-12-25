package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.StrikePhase;

/** The players that fight the simulated duels. */
final class Styles {
    private Styles() {}

    /** Runs at it with the attack button held down. */
    static Duel.Style masher() {
        return d -> {
            d.walk(d.distance() > 1.6 ? 1 : 0, 0);
            if (d.distance() < 4) d.attack();
        };
    }

    /**
     * Watches and answers. Takes from 5 to 7 ticks to understand what is coming, presses about when it should, and one
     * time out of {@code oneFailsIn} does nothing.
     */
    static final class Reader implements Duel.Style {
        private final int oneFailsIn;
        private Blow seen;
        private int seenIndex = -1;
        private long pressAt = Long.MAX_VALUE;
        private boolean dashes;
        private long lowerAt;
        private long openAt;
        private int weave = 1;
        private long weaveAt;
        /** Striking would give up what is left of the dash. */
        private long calmUntil;

        Reader(int oneFailsIn) {
            this.oneFailsIn = oneFailsIn;
        }

        @Override
        public void act(Duel d) {
            watch(d);
            if (d.now >= pressAt) {
                pressAt = Long.MAX_VALUE;
                if (dashes) {
                    if (d.dash(0.2, weave)) calmUntil = d.now + 7;
                } else {
                    d.raiseGuard();
                    lowerAt = d.now + 9;
                }
                return;
            }
            if (d.guard.held()) {
                if (d.now >= lowerAt || d.staggered()) d.lowerGuard();
                return;
            }
            boolean magic = d.mind instanceof ArcanistMind;
            boolean coming = pressAt != Long.MAX_VALUE;
            boolean open = d.staggered() && d.staggeredUntil - d.now > 3 || d.resting();
            if (!open) {
                openAt = 0;
            } else if (openAt == 0) {
                openAt = d.now + 3;
            }
            Stance stance = d.mind.stance();
            boolean opening = open && d.now >= openAt
                    || magic && !coming && stance != Stance.AEGIS && stance != Stance.STEP;
            if (opening && d.distance() < 3 && d.now >= calmUntil) {
                d.walk(d.distance() > 2 ? 1 : 0, 0);
                d.attack();
            } else if (magic) {
                chase(d, stance, coming);
            } else if (open) {
                d.walk(1, 0);
            } else {
                d.walk(d.distance() > 3.6 ? 1 : d.distance() < 3 ? -1 : 0, 0.5);
            }
        }

        /** Straight at it while its hands are down, sideways while it casts; the dash makes up for its running away. */
        private void chase(Duel d, Stance stance, boolean coming) {
            if (d.now >= weaveAt) {
                weave = -weave;
                weaveAt = d.now + 14 + d.random.nextInt(10);
            }
            boolean casts = d.cycle.busy() || d.bolts() > 0;
            if (stance == Stance.AEGIS && d.distance() < 4) {
                d.walk(-0.3, weave);
            } else if (!casts && !coming && d.distance() > 3.5 && d.distance() < 9 && stance != Stance.AEGIS) {
                d.dash(1, 0.1 * weave);
                d.walk(1, 0);
            } else {
                d.walk(casts && d.distance() > 4 ? 0.4 : 1, casts ? weave : 0);
            }
        }

        /** A new warning: decides when to answer it, and how. */
        private void watch(Duel d) {
            Blow blow = d.blow();
            if (blow == null || d.cycle.phase() != StrikePhase.WINDUP) {
                if (blow == null) seen = null;
                return;
            }
            if (blow == seen && d.cycle.index() == seenIndex) return;
            seen = blow;
            seenIndex = d.cycle.index();
            if (d.random.nextInt(oneFailsIn) == 0) return;
            long lands = d.now + blow.windup() - d.cycle.elapsed();
            long reacts = d.now + 5 + d.random.nextInt(3);
            boolean steel = blow.parryable();
            boolean bolt = blow.power() == BlowPower.MAGIC && !blow.id().equals(ArcanistBlows.REPULSION);
            if (bolt && d.distance() > 5) return; // Weaving is enough.
            if (blow.id().equals(ArcanistBlows.REPULSION) && d.distance() > 5.5) return;
            dashes = !steel;
            double early = (steel ? 2.5 : bolt ? 0 : 3) + d.random.nextGaussian() * 1.3;
            pressAt = Math.max(reacts, Math.round(lands - early));
        }
    }

    /**
     * Never fails: parries steel and dashes from the rest at the last moment, and strikes whenever nothing is coming,
     * even into the guard that shines. If this one is ever hurt, something cannot be avoided.
     */
    static final class Flawless implements Duel.Style {
        private long lowerAt;
        private int way = 1;

        @Override
        public void act(Duel d) {
            if (d.guard.held()) {
                if (d.now >= lowerAt || d.staggered()) d.lowerGuard();
                return;
            }
            Blow blow = d.blow();
            boolean comes = blow != null && d.cycle.phase() == StrikePhase.WINDUP;
            int left = comes ? blow.windup() - d.cycle.elapsed() : 0;
            if (comes && blow.parryable()) {
                if (left <= 3) {
                    d.raiseGuard();
                    lowerAt = d.now + 6;
                }
                return;
            }
            boolean flying = d.boltComesWithin(3) || comes && left <= 1 && d.distance() < 5
                    && (blow.id().equals(ArcanistBlows.BOLT) || blow.id().equals(ArcanistBlows.CHARGED));
            if (flying || comes && blow.power() == BlowPower.UNSTOPPABLE && left <= 4
                    || comes && blow.id().equals(ArcanistBlows.REPULSION) && left <= 3) {
                if (d.dash(0.6, way)) way = -way;
                return;
            }
            if (comes || d.boltComesWithin(12)) {
                d.walk(1, way); // Its hands stay free, and the dash ready.
                return;
            }
            d.walk(d.distance() > 1.5 ? 1 : 0, 0);
            if (d.distance() < 2.3 && d.mind.stance() != Stance.GUARD && d.mind.stance() != Stance.AEGIS) d.attack();
        }
    }
}
