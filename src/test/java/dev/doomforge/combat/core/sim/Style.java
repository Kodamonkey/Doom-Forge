package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;

/** What a player does with their hands. Asked once a tick; one for each duel. */
@FunctionalInterface
public interface Style {
    void act(PlayerSim p);

    /**
     * The same one, who has met this kind before: does not turn round while something is on its way, and waits for it where
     * it does itself harm.
     */
    default Style steady() { return this; }

    /** Runs at it with the attack button held down, pressing without a rest. */
    static Style masher() {
        return p -> {
            p.walk(p.distance() > 1.6 ? 1 : 0, 0);
            if (p.distance() < 4) p.hands.attack(true);
        };
    }

    /**
     * Clicks without looking, sees one warning in two, late, and holds the guard up until the attack is over
     * (nucleo-tiempos.md, 9 and 10).
     */
    static Style novice() { return new Watcher(new Nerves(9, 12, 2, 0, 0, 0, 9), false, true, Answers.HOLD); }

    /** The one that the rivals were tuned with: watches and answers, and one time out of six does nothing. */
    static Style reader() { return new Watcher(Nerves.READER, false, false, Answers.PARRY); }

    /** The same, that does nothing one time out of so many. */
    static Style reader(int fails) { return new Watcher(Nerves.READER.failing(fails), false, false, Answers.PARRY); }

    /** Fails once in twenty, looks for the last moment, strikes on the beat and does not wait for an opening. */
    static Style master() { return new Watcher(Nerves.MASTER, true, true, Answers.PARRY); }

    /** A reader that never raises the guard: everything with the dash. */
    static Style onlyDash() { return new Watcher(Nerves.READER, false, false, Answers.DASH); }

    /** A reader that only strikes criticals and leaves the rest to its feet. */
    static Style onlyParry() { return new Watcher(Nerves.READER, false, false, Answers.WAIT); }

    /**
     * The novice, the master and the dash alone played the other way: waiting for openings the first two, striking
     * whenever nothing is coming the third. The design does not say which; the goals are read with both.
     */
    static Style patientNovice() { return new Watcher(new Nerves(9, 12, 2, 0, 0, 0, 9), false, false, Answers.HOLD); }

    static Style patientMaster() { return new Watcher(Nerves.MASTER, true, false, Answers.PARRY); }

    static Style pressingDash() { return new Watcher(Nerves.READER, false, true, Answers.DASH); }

    /** Runs at it with the guard held and clicking without a rest: whatever form comes. */
    static Style formMasher() {
        return p -> {
            p.walk(p.distance() > 1.6 ? 1 : 0, 0);
            if (p.distance() > 4 && !p.hands.guardHeld()) return;
            p.hands.raiseGuard();
            p.hands.attack(true);
        };
    }

    /** A reader with the twin blades branch: a counter or a storm after each parry, and the chain for the openings. */
    static Style bladeReader() { return new Watcher(Nerves.READER, false, false, Answers.PARRY, Forms.ANSWER); }

    /** The same, with a form also at the start of every opening. */
    static Style formReader() { return new Watcher(Nerves.READER, false, false, Answers.PARRY, Forms.ALWAYS); }

    /** The first one, with a storm at the start of an opening when the streak is full. */
    static Style stormReader() { return new Watcher(Nerves.READER, false, false, Answers.PARRY, Forms.STORM); }

    static Style stormMaster() { return new Watcher(Nerves.MASTER, true, true, Answers.PARRY, Forms.STORM); }

    static Style bladeMaster() { return new Watcher(Nerves.MASTER, true, true, Answers.PARRY, Forms.ANSWER); }

    static Style formMaster() { return new Watcher(Nerves.MASTER, true, true, Answers.PARRY, Forms.ALWAYS); }

    /** When a {@link Watcher} asks for a form of the twin blades branch. */
    enum Forms {
        NEVER, ANSWER, STORM, ALWAYS;

        /** At the start of an opening, with this one to be had. */
        boolean opensWith(Form form) { return this == ALWAYS || this == STORM && form == Form.EDGE_STORM; }
    }

    /** On the beat and out of its movements, without a parry. */
    static Style dancer() { return new Watcher(Nerves.DANCER, true, false, Answers.DANCE); }

    /** Never fails. If this one is ever hurt, something cannot be avoided. */
    static Style flawless() { return new Flawless(); }

    /** What a {@link Watcher} answers a blow with. */
    enum Answers {
        /** Steel with a parry; the dash for what nothing stops. */
        PARRY,
        /** The same, and the guard stays up. */
        HOLD,
        /** Everything with the dash. */
        DASH,
        /** Steel with a parry, a step aside for the rest, and no strike but the critical. */
        WAIT,
        /** A roll under what passes high, the dash for the rest. */
        DANCE
    }

    /**
     * How good somebody is.
     *
     * @param from       ticks to understand a warning, at least; {@code to}, at most
     * @param fails      one time out of so many does nothing
     * @param parryEarly ticks before the contact at which it tries to raise the guard; {@code dashEarly}, to dash
     * @param shakes     how far from that it presses, as a deviation
     * @param opening    ticks to see that the rival is open
     */
    record Nerves(int from, int to, int fails, double parryEarly, double dashEarly, double shakes, int opening) {
        Nerves failing(int one) { return new Nerves(from, to, one, parryEarly, dashEarly, shakes, opening); }

        static final Nerves READER = new Nerves(5, 7, 6, 1.5, 2, 1.3, 3);
        static final Nerves MASTER = new Nerves(5, 7, 20, 1, 1.5, 0.6, 1);
        static final Nerves DANCER = new Nerves(5, 7, 6, 1.5, 1.5, 1, 2);
    }

    /** Keeps its distance, answers what comes and strikes when the rival is open. */
    final class Watcher implements Style {
        private static final long NOT_YET = Long.MAX_VALUE;
        private static final int GUARD_TICKS = 9;
        /** Striking would give up what is left of the dash. */
        private static final int CALM = 7;
        /** With less than this it looks for the time to drink. */
        private static final float THIRSTY = 10;
        private static final double DRINKS_FROM = 6.5;
        private static final int DRINKING = 26;
        /** Ticks that the floor has to glow before it is noticed. */
        private static final int SEES_FIRE = 8;
        private static final double JUMPS_BEFORE = 3;
        private static final double RUNNER_NEAR = 4.5;
        private static final double[] TURNS = {0, 0.5, -0.5, 1, -1, 1.6, -1.6};
        /** What flies arrives later than the blow that throws it. */
        private static final double ONCE_THROWN = 3;

        private final Nerves nerves;
        private final boolean onBeat;
        private final Answers answers;
        /** Strikes also when the rival is not open, if nothing is seen coming. */
        private final boolean presses;
        private Blow seen;
        private int seenIndex = -1;
        private long pressAt = NOT_YET;
        /** Until then the warning has not reached its head: it goes on with what it was doing. */
        private long knowsAt;
        private boolean steel;
        private boolean high;
        /** Going aside until the blow is over. */
        private boolean steps;
        private long lowerAt;
        private long openAt;
        private long calmUntil;
        private long clickAt;
        private long clickFor = -1;
        private final Forms forms;
        /** The guard is up only to ask for a form. */
        private boolean asks;
        /** {@link Style#steady}. */
        private boolean steady;
        /** To which side it goes, from one while to the next. */
        private int weave = 1;
        private long weaveAt;
        private long ringSeen;
        private boolean ringMissed;
        private long shadeSeen;
        /** The blow with which it runs at the player, if they have understood it. */
        private Blow runner;
        private boolean dashed;
        /** It has asked for a dash too soon, and will not press again until there is one. */
        private boolean waitsForDash;

        Watcher(Nerves nerves, boolean onBeat, boolean presses, Answers answers) {
            this(nerves, onBeat, presses, answers, Forms.NEVER);
        }

        Watcher(Nerves nerves, boolean onBeat, boolean presses, Answers answers, Forms forms) {
            this.forms = forms;
            this.nerves = nerves;
            this.onBeat = onBeat;
            this.answers = answers;
            this.presses = presses;
        }

        @Override
        public Style steady() {
            steady = true;
            return this;
        }

        @Override
        public void act(PlayerSim p) {
            decide(p);
            if (!p.foe.hot(p.x, p.z, SEES_FIRE)) keepOffFire(p);
        }

        private void decide(PlayerSim p) {
            double out = p.foe.burstsWithin();
            if (out > 0) { // Out of its reach, and back in while it still rests.
                pressAt = NOT_YET;
                p.hands.lowerGuard();
                p.walk(p.distance() < out ? -1 : 0, 0);
                return;
            }
            watch(p);
            hear(p);
            if (forms != Forms.NEVER && inForm(p)) return;
            if (p.now >= pressAt) {
                pressAt = NOT_YET;
                answer(p);
                return;
            }
            if (steps && p.warned()) {
                p.walk(0, 1);
                return;
            }
            steps = false;
            if (p.hands.guardHeld()) {
                boolean over = answers == Answers.HOLD ? !p.warned() && p.now >= lowerAt - GUARD_TICKS + 3 : p.now >= lowerAt;
                if (over || p.staggered()) p.hands.lowerGuard();
                return;
            }
            boolean coming = pressAt != NOT_YET;
            if (runner != null && avoids(p)) return;
            if (p.foe.hot(p.x, p.z, SEES_FIRE)) {
                leaveFire(p);
                return;
            }
            if (p.foe.away()) {
                if (p.flask > 0 && p.health() < 20 - THIRSTY / 2) p.drink();
                p.walk(p.distance() > 6 ? 1 : p.distance() < 5 ? -1 : 0, 0);
                return;
            }
            boolean open = p.foe.open();
            if (!open) {
                openAt = 0;
            } else if (openAt == 0) {
                openAt = p.now + nerves.opening();
            }
            if (p.flask > 0 && p.health() < THIRSTY && !coming && p.now >= calmUntil && drinks(p, open)) return;
            boolean opening = open && p.now >= openAt || p.foe.exposed() && !coming;
            if (opening && p.distance() < 3 && p.now >= calmUntil) {
                p.walk(p.distance() > 2 ? 1 : 0, 0);
                strike(p);
            } else if (p.foe.casts()) {
                chase(p, coming);
            } else if (open) {
                p.walk(1, 0);
            } else if (steady && p.foe.post() != null) {
                double[] post = p.foe.post();
                p.run(post[0], post[1]);
            } else if (presses && (!coming || p.now < knowsAt) && p.now >= calmUntil) {
                p.walk(p.distance() > 1.6 ? 1 : 0, 0);
                if (p.distance() < 3) strike(p);
            } else {
                p.walk(p.distance() > 3.6 ? 1 : p.distance() < 3 ? -1 : 0, 0.5);
            }
        }

        /** From far away, or with it on its knees; if it only rests, that is the time to get away. True if it takes the tick. */
        private boolean drinks(PlayerSim p, boolean open) {
            boolean away = p.distance() > DRINKS_FROM && !p.cycle.busy() && !p.foe.arrivesWithin(20);
            if (away || p.staggered() && p.staggeredUntil - p.now > DRINKING) {
                p.drink();
                return true;
            }
            if (p.foe.lumbers() && !open && !p.cycle.busy()) {
                retreat(p);
                return true;
            }
            return open && p.hands.canDash() && p.dash(-1, 0.2 * weave);
        }

        /** What is not the blow under way: a shock along the floor, or a cut that comes from somewhere else. */
        private void hear(PlayerSim p) {
            Foe.Ring ring = p.foe.ring();
            if (ring != null) {
                if (ring.began() != ringSeen) {
                    ringSeen = ring.began();
                    ringMissed = p.random.nextInt(nerves.fails()) == 0;
                }
                double gap = Math.hypot(p.x - ring.x(), p.z - ring.z()) - BlowShape.PLAYER_HALF_WIDTH - ring.radius();
                if (!ringMissed && gap > -0.5 && gap < ring.speed() * JUMPS_BEFORE) p.hands.jump();
            }
            Foe.Shade shade = p.foe.shade();
            if (shade != null && shade.at() != shadeSeen) {
                shadeSeen = shade.at();
                if (p.random.nextInt(nerves.fails()) == 0) return;
                boolean near = Math.hypot(p.x - shade.x(), p.z - shade.z()) < shade.reach() + 1;
                if (!near || pressAt != NOT_YET) return;
                steel = true;
                high = false;
                knowsAt = p.now + nerves.from();
                boolean parries = answers != Answers.DASH && answers != Answers.DANCE;
                pressAt = Math.round(shade.at() - 1 - (parries ? nerves.parryEarly() : nerves.dashEarly())
                        - p.random.nextGaussian() * nerves.shakes());
            }
        }

        /**
         * Something runs at it: first to where it had better run, and once it no longer turns, out of its way. True if it takes
         * the tick.
         */
        private boolean avoids(PlayerSim p) {
            if (p.blow() != runner || p.resting()) {
                runner = null;
                return false;
            }
            if (p.now < knowsAt) return false;
            double[] post = steady ? p.foe.post() : null;
            if (!p.cycle.locked()) {
                if (post == null) p.walk(0, weave); else p.run(post[0], post[1]);
                return true;
            }
            BlowShape.Spot at = p.spot(p.x, p.z, 0, 0);
            double clear = p.foe.half() * Math.sqrt(2) + 1;
            if (at.ahead() < -1 || Math.abs(at.aside()) > clear) return true;
            double way = at.aside() >= 0 ? 1 : -1;
            double toX = p.foe.facingZ * way;
            double toZ = -p.foe.facingX * way;
            if (!p.foe.holds(p.x + toX * 1.2, p.z + toZ * 1.2)) {
                toX = -toX;
                toZ = -toZ;
            }
            if (at.ahead() < RUNNER_NEAR && answers != Answers.WAIT && !dashed && p.hands.dash(toX, toZ)) {
                dashed = true;
                calmUntil = p.now + CALM;
            }
            p.run(p.x + toX * 2, p.z + toZ * 2);
            return true;
        }

        /** To the nearest floor that does not burn. */
        private static void leaveFire(PlayerSim p) {
            double best = 99;
            double toX = p.x;
            double toZ = p.z;
            for (int i = 0; i < 16; i++) {
                double sin = Math.sin(i * Math.PI / 8);
                double cos = Math.cos(i * Math.PI / 8);
                for (double far = 0.5; far < Math.min(best, 8); far += 0.5) {
                    double x = p.x + sin * far;
                    double z = p.z + cos * far;
                    if (!p.foe.holds(x, z) || p.foe.hot(x, z, 0)) continue;
                    best = far;
                    toX = x;
                    toZ = z;
                }
            }
            p.run(toX, toZ);
        }

        /** Nobody walks into the fire with their eyes open: around it, or not at all. */
        private static void keepOffFire(PlayerSim p) {
            double dx = p.moveX;
            double dz = p.moveZ;
            if (dx == 0 && dz == 0) return;
            for (double turn : TURNS) {
                double x = dx * Math.cos(turn) - dz * Math.sin(turn);
                double z = dx * Math.sin(turn) + dz * Math.cos(turn);
                if (p.foe.hot(p.x + x * 2, p.z + z * 2, SEES_FIRE)) continue;
                p.moveX = x;
                p.moveZ = z;
                return;
            }
            p.moveX = 0;
            p.moveZ = 0;
        }

        /** Where there is the most room between both. */
        private static void retreat(PlayerSim p) {
            double most = 0;
            double toX = p.x;
            double toZ = p.z;
            for (int i = 0; i < 16; i++) {
                double x = p.x + Math.sin(i * Math.PI / 8) * 3;
                double z = p.z + Math.cos(i * Math.PI / 8) * 3;
                double room = Math.hypot(x - p.fx, z - p.fz);
                if (room <= most || !p.foe.holds(x, z) || p.foe.hot(x, z, SEES_FIRE)) continue;
                most = room;
                toX = x;
                toZ = z;
            }
            p.run(toX, toZ);
        }

        /** Straight at it while its hands are down, sideways while it casts; the dash makes up for its running away. */
        private void chase(PlayerSim p, boolean coming) {
            boolean casts = p.cycle.busy() || p.foe.flying() > 0;
            boolean covered = p.foe.guards();
            if (p.now >= weaveAt && !(steady && casts)) {
                weave = -weave;
                weaveAt = p.now + 14 + p.random.nextInt(10);
            }
            if (covered && p.distance() < 4) {
                p.walk(-0.3, weave);
            } else if (!casts && !coming && p.distance() > 3.5 && p.distance() < 9 && !covered) {
                if (p.hands.canDash()) p.dash(1, 0.1 * weave);
                p.walk(1, 0);
            } else {
                p.walk(casts && p.distance() > 4 ? 0.4 : 1, casts ? weave : 0);
            }
        }

        /** True if a form takes the hands on this tick. */
        private boolean inForm(PlayerSim p) {
            Blades blades = p.hands.blades;
            boolean comes = p.now >= pressAt;
            if (blades.active()) {
                p.hands.lowerGuard();
                asks = false;
                return !comes || !blades.canCut();
            }
            if (!p.hands.guardHeld()) {
                asks = false;
                return false;
            }
            if (comes) {
                p.hands.lowerGuard(); // Pressed again, or it parries nothing.
                return false;
            }
            if (!asks && !blades.answers()) return false;
            if (blades.next().isEmpty() || asks && p.now >= lowerAt) {
                asks = false;
                return false;
            }
            p.hands.attack(true);
            return true;
        }

        private void answer(PlayerSim p) {
            if (steel && answers != Answers.DASH && answers != Answers.DANCE) {
                p.hands.raiseGuard();
                lowerAt = p.now + GUARD_TICKS;
            } else if (answers == Answers.WAIT) {
                steps = true;
                p.walk(0, 1);
            } else if (answers == Answers.DANCE && high && p.roll(0.6, 1)) {
                calmUntil = p.now + 3;
            } else if ((!waitsForDash || p.hands.canDash()) && p.dash(0.2, weave)) {
                calmUntil = p.now + CALM;
                waitsForDash = false;
            } else if (steady && (p.cycle.busy() || p.foe.flying() > 0)) {
                pressAt = p.now + 1; // It has just dashed: as soon as it can.
                waitsForDash = true;
                p.walk(0.3, weave);
            }
        }

        /** A new warning: decides when to answer it, and how. */
        private void watch(PlayerSim p) {
            Blow blow = p.blow();
            if (blow != null && !p.foe.harms(blow)) return;
            if (blow == null || !p.warned()) {
                if (blow == null) seen = null;
                return;
            }
            if (blow == seen && p.cycle.index() == seenIndex) return;
            if (steady && blow.power() == BlowPower.MAGIC && p.distance() > 5) return; // Not yet: it may still get closer.
            seen = blow;
            seenIndex = p.cycle.index();
            if (p.random.nextInt(nerves.fails()) == 0) return;
            long lands = p.now + blow.windup() - p.cycle.elapsed() - 1; // The rival moves after the player.
            long reacts = p.now + nerves.from() + p.random.nextInt(nerves.to() - nerves.from() + 1);
            if (p.distance() > p.foe.safeFrom(blow)) return;
            knowsAt = reacts;
            waitsForDash = false;
            if (blow.lunge().charges()) {
                runner = blow;
                dashed = false;
                return;
            }
            steel = blow.parryable();
            high = blow.shape().from() > 0;
            double early = (steel && answers != Answers.DASH && answers != Answers.DANCE ? nerves.parryEarly()
                    : p.foe.throwsWith(blow) ? nerves.dashEarly() - ONCE_THROWN : nerves.dashEarly()) + p.random.nextGaussian() * nerves.shakes();
            boolean atOnce = nerves.shakes() == 0 || !steel && answers == Answers.WAIT;
            pressAt = atOnce ? reacts : Math.max(reacts, Math.round(lands - early));
        }

        private void strike(PlayerSim p) {
            if (answers == Answers.WAIT && !p.criticalReady()) return;
            if (!p.hands.combo.active() && p.hands.blades.next().filter(forms::opensWith).isPresent()) {
                p.hands.raiseGuard();
                asks = true;
                lowerAt = p.now + GUARD_TICKS;
                return;
            }
            if (!onBeat || !p.hands.combo.active() || !p.hands.combo.spec().hasBeat()) {
                p.hands.attack(true);
                return;
            }
            long hit = p.hands.combo.hitStart();
            if (hit != clickFor) { // Hears the beat of this hit, and now and then it does not.
                clickFor = hit;
                int from = p.hands.combo.spec().beatFrom();
                int last = p.hands.combo.spec().link();
                clickAt = hit + (p.random.nextInt(nerves.fails()) == 0 ? 1 : from + p.random.nextInt(last - from + 1));
            }
            if (p.now >= clickAt) {
                clickAt = NOT_YET;
                p.hands.attack(true);
            }
            if (answers == Answers.DANCE && p.hands.combo.landed() && p.hands.combo.hitIndex() == 1) {
                boolean safe = p.staggered() || p.resting();
                if (safe && p.hands.dashIn() > 0) p.roll(1, 0.4); else if (safe) p.dash(1, 0);
            }
        }
    }

    /** Parries steel, dashes from the rest at the last moment and strikes whenever nothing is coming. */
    final class Flawless implements Style {
        private long lowerAt;
        private int way = 1;

        @Override
        public void act(PlayerSim p) {
            if (p.hands.guardHeld()) {
                if (p.now >= lowerAt || p.staggered()) p.hands.lowerGuard();
                return;
            }
            double out = p.foe.burstsWithin();
            if (out > 0) {
                p.walk(p.distance() < out ? -1 : 0, 0);
                return;
            }
            Blow blow = p.blow();
            boolean comes = blow != null && p.foe.harms(blow) && p.warned();
            int left = comes ? blow.windup() - p.cycle.elapsed() : 0;
            if (comes && blow.parryable()) {
                if (left <= 3) {
                    p.hands.raiseGuard();
                    lowerAt = p.now + 6;
                }
                return;
            }
            boolean thrown = comes && p.foe.throwsWith(blow);
            boolean flying = p.foe.arrivesWithin(3) || thrown && left <= 1 && p.distance() < 5;
            if (flying || comes && blow.power() == BlowPower.UNSTOPPABLE && left <= 4
                    || comes && blow.power() == BlowPower.MAGIC && !thrown && left <= 3) {
                if (p.dash(0.6, way)) way = -way;
                return;
            }
            if (comes || p.foe.arrivesWithin(12)) {
                p.walk(1, way); // Its hands stay free, and the dash ready.
                return;
            }
            p.walk(p.distance() > 1.5 ? 1 : 0, 0);
            if (p.distance() < 2.3 && !p.foe.guards()) p.hands.attack(true);
        }
    }
}
