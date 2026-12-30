package dev.doomforge.rival.core;

import dev.doomforge.foe.core.BlowShape;

/**
 * The numbers of Oren (first version design, section 12) on top of those of a knight. Times in ticks.
 *
 * @param steady share of a parry's stagger that he allows: he keeps his feet better than any other knight
 * @param plate  share of a hit that goes through his plate while he stands; on his knees he takes it whole
 */
public record OrenTuning(KnightTuning knight, Four four, Oath oath, float steady, float plate) {
    /**
     * The chain of four: the last one is held longer than the others.
     *
     * @param everyMin from one to the next, at least; {@code everyMax}, at most
     */
    public record Four(int lastWindup, float lastDamage, int recovery, int everyMin, int everyMax) {}

    /**
     * @param from         share of his health at which he swears for the first time
     * @param ticks        how long it holds
     * @param again        from the end of one to the next
     * @param windup       of the ceremony, during which nothing hurts him
     * @param recovery     after it, still on his knee
     * @param reach        blocks the shock of it runs along the ground
     * @param speed        of the shock, in blocks per tick
     * @param postureTimes how much more posture a parry takes
     * @param guardTimes   how much more stamina it costs to stop his blows
     */
    public record Oath(double from, int ticks, int again, int windup, int recovery, float damage, double reach,
            double speed, float postureTimes, float guardTimes) {}

    public static OrenTuning defaults() {
        KnightTuning k = KnightTuning.defaults();
        KnightTuning.Strong s = k.strong();
        PostureTuning p = k.posture();
        return new OrenTuning(k.withBody(new RivalBody(160, 10, 4.1, 5.2))
                .withPosture(new PostureTuning(p.max(), 8, 60, p.brokenTicks(), p.hit(), p.lastHit(), p.light(), p.heavy(),
                        13, 40, 12, 15, p.bolt(), p.chargedBolt(), p.convergence()))
                .withSlashes(new KnightTuning.Slashes(3.0, 1.6, 0.9, 7.5f, 11, 10, 16, 3, 8, 18))
                .withStrong(new KnightTuning.Strong(12, 16, 24, 22, 110, 190, 14, 20, 28, s.redShare()))
                .withGuard(new KnightTuning.Guard(4.2, 0.65, 0.15, 0.1, 80, 40, 3)),
                new Four(15, 10, 22, 130, 220),
                new Oath(0.5, 240, 400, 40, 26, 8, 4.5, 0.4, 2, 2), 0.6f, 0.25f);
    }

    /** With the high sweeps: the second of his slashes passes over whoever rolls. */
    public OrenTuning withHighSweep() {
        return new OrenTuning(knight.withSweep(BlowShape.HIGH_SWEEP), four, oath, steady, plate);
    }

    /** While the oath holds he only attacks, and with nothing that steel does not turn back. */
    public KnightTuning sworn() {
        KnightTuning.Slashes s = knight.slashes();
        KnightTuning.Strong g = knight.strong();
        KnightTuning.Guard c = knight.guard();
        KnightTuning.Shine w = knight.shine();
        return knight.withPosture(knight.posture().withParried(knight.posture().parried() * oath.postureTimes()))
                .withSlashes(new KnightTuning.Slashes(s.reach(), s.lunge(), s.step(), s.damage(), s.firstWindup(),
                        s.nextWindup(), s.recovery(), s.longest(), s.pauseMin() / 2, s.pauseMax() / 2,
                        s.sweep(), s.lock()))
                .withStrong(new KnightTuning.Strong(g.damage(), g.quick(), g.slow(), g.recovery(), g.everyMin(),
                        g.everyMax(), g.redDamage(), g.redWindup(), g.redRecovery(), 0))
                .withGuard(new KnightTuning.Guard(c.within(), c.chance() * 0.7, c.learning(), c.stepChance(), c.stepEvery(),
                        c.longest() / 2, c.blocksToReply()))
                .withShine(new KnightTuning.Shine(0, w.ticks(), w.parryFrom(), w.every(), w.replyWindup()));
    }
}
