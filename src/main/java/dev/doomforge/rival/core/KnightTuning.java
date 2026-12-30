package dev.doomforge.rival.core;

import dev.doomforge.foe.core.BlowShape;

/** The numbers of a knight (fights design, 10.3); the config layer builds one of these. Times in ticks. */
public record KnightTuning(RivalBody body, PostureTuning posture, Slashes slashes, Strong strong, Punish punish,
        Guard guard, Shine shine) {
    /**
     * Its usual blows.
     *
     * @param reach    blocks from centre to centre
     * @param lunge    what the first one of a chain steps forward; {@code step}, the next ones
     * @param longest  slashes of its longest chain
     * @param pauseMin rest between two attacks, at least, once it has recovered; {@code pauseMax}, at most
     * @param sweep    blocks above the ground from which the second one cuts: whoever is lower goes under it
     * @param lock     ticks before the contact at which its blows of steel stop turning
     */
    public record Slashes(double reach, double lunge, double step, float damage, int firstWindup, int nextWindup,
            int recovery, int longest, int pauseMin, int pauseMax, double sweep, int lock) {
        /** Without the new core: all of them from the ground up. */
        public Slashes(double reach, double lunge, double step, float damage, int firstWindup, int nextWindup,
                int recovery, int longest, int pauseMin, int pauseMax) {
            this(reach, lunge, step, damage, firstWindup, nextWindup, recovery, longest, pauseMin, pauseMax, 0, 2);
        }
    }

    /**
     * The blows that glow, green or red.
     *
     * @param quick           the shorter warning of the green one; {@code slow}, the longer: whoever dashes too soon is caught
     * @param redShare        share of them that nothing stops
     */
    public record Strong(float damage, int quick, int slow, int recovery, int everyMin, int everyMax, float redDamage,
            int redWindup, int redRecovery, double redShare) {
    }

    /**
     * What it does to whoever eats, drinks or draws a bow within {@code within} blocks.
     *
     * @param chase ticks that it runs at whoever has just thrown a spell at it from further away
     */
    public record Punish(float damage, int windup, int recovery, double within, int every, int chase) {
        /** Without the new core it only walks. */
        public Punish(float damage, int windup, int recovery, double within, int every) {
            this(damage, windup, recovery, within, every, 0);
        }
    }

    /**
     * @param within        blocks at which it answers a blow that begins
     * @param chance        of having the guard up in time
     * @param learning      how much that grows with each hit it takes outside a stagger
     * @param stepChance    of stepping aside instead, once every {@code stepEvery}
     * @param longest       ticks it holds it
     * @param blocksToReply hits it stops in a row before it strikes back
     */
    public record Guard(double within, double chance, double learning, double stepChance, int stepEvery,
            int longest, int blocksToReply) {
    }

    /**
     * The guard that shines white.
     *
     * @param chance     of showing it in a pause
     * @param parryFrom  ticks it has been shining when it begins to parry: until then anybody can still hold back
     * @param replyWindup warning of the blow that follows a parry
     */
    public record Shine(double chance, int ticks, int parryFrom, int every, int replyWindup) {
    }

    public static KnightTuning defaults() {
        return new KnightTuning(new RivalBody(100, 10, 4, 4.8), PostureTuning.defaults(),
                new Slashes(2.6, 1.5, 0.8, 8, 11, 10, 16, 3, 8, 16),
                new Strong(11, 16, 22, 22, 120, 200, 13, 20, 28, 0.25),
                new Punish(5, 9, 16, 5, 40),
                new Guard(4, 0.6, 0.15, 0.15, 80, 40, 3),
                new Shine(0.5, 18, 7, 100, 16));
    }

    public KnightTuning withBody(RivalBody value) {
        return new KnightTuning(value, posture, slashes, strong, punish, guard, shine);
    }

    public KnightTuning withPosture(PostureTuning value) {
        return new KnightTuning(body, value, slashes, strong, punish, guard, shine);
    }

    public KnightTuning withSlashes(Slashes value) {
        return new KnightTuning(body, posture, value, strong, punish, guard, shine);
    }

    /**
     * With the new core: it follows whoever moves away from its blows, rests less, runs at whoever throws spells at it
     * from afar, its second slash passes over whoever rolls, and a Convergence tells on it without a guard too. A rest that
     * somebody has changed in the settings stays as they want it.
     */
    public KnightTuning withNewCore() {
        Slashes s = slashes;
        int rest = s.recovery == defaults().slashes.recovery ? 12 : s.recovery;
        Punish p = punish;
        return withPunish(new Punish(p.damage, p.windup, p.recovery, p.within, p.every, 200))
                .withSlashes(new Slashes(s.reach, 2.5, 1.6, s.damage, s.firstWindup, s.nextWindup, rest, s.longest,
                        s.pauseMin, s.pauseMax, BlowShape.HIGH_SWEEP, 1))
                .withPosture(posture.withBareConvergence(65));
    }

    /** @param sweep see {@link Slashes}; 0 for all of them from the ground up */
    public KnightTuning withSweep(double sweep) {
        Slashes s = slashes;
        return withSlashes(new Slashes(s.reach, s.lunge, s.step, s.damage, s.firstWindup, s.nextWindup, s.recovery, s.longest,
                s.pauseMin, s.pauseMax, sweep, s.lock));
    }

    public KnightTuning withStrong(Strong value) {
        return new KnightTuning(body, posture, slashes, value, punish, guard, shine);
    }

    public KnightTuning withGuard(Guard value) {
        return new KnightTuning(body, posture, slashes, strong, punish, value, shine);
    }

    public KnightTuning withPunish(Punish value) {
        return new KnightTuning(body, posture, slashes, strong, value, guard, shine);
    }

    public KnightTuning withShine(Shine value) {
        return new KnightTuning(body, posture, slashes, strong, punish, guard, value);
    }
}
