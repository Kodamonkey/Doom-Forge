package dev.doomforge.playtest;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.RuneKnight;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.KnightMind;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.Senses;
import dev.doomforge.rival.core.Stance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * The knight that teaches: the same four attacks over and over, with a rest after each one. It never covers itself nor
 * steps aside, and it is whole again each time its posture breaks. The client only sees a knight.
 */
final class MasterKnight extends RuneKnight {
    MasterKnight(Level level) {
        super(RivalEntities.RUNE_KNIGHT.get(), level);
        setCustomName(Component.literal("Maestro"));
    }

    @Override
    protected KnightTuning tuning() {
        KnightTuning t = super.tuning();
        KnightTuning.Guard g = t.guard();
        KnightTuning.Shine s = t.shine();
        KnightTuning.Punish p = t.punish();
        return t.withGuard(new KnightTuning.Guard(g.within(), 0, 0, 0, g.stepEvery(), g.longest(), g.blocksToReply()))
                .withShine(new KnightTuning.Shine(0, s.ticks(), s.parryFrom(), s.every(), s.replyWindup()))
                .withPunish(new KnightTuning.Punish(p.damage(), p.windup(), p.recovery(), 0, p.every()));
    }

    @Override
    protected Mind createMind(long now) {
        return new Lesson(tuning(), random::nextFloat, now);
    }

    /** It is thrown away with its station, not left waiting. */
    @Override
    protected boolean seeksRevenge() {
        return false;
    }

    @Override
    protected void onStance(Stance stance) {
        super.onStance(stance);
        if (stance == Stance.BROKEN) {
            setHealth(getMaxHealth());
        }
    }

    private static final class Lesson extends KnightMind {
        private static final int REST = 30;
        private static final int HIGH_SWEEP_WARNING = 12;
        private static final int PARTS = 4;

        private int part;
        private long restUntil;

        private Lesson(KnightTuning tuning, Chance chance, long now) {
            super(tuning, chance, now);
        }

        @Override
        protected void held(long now, Senses s) {
            super.held(now, s);
            restUntil = now + REST;
        }

        @Override
        protected Plan decide(long now, Senses s) {
            return now < restUntil ? Plan.walk(Plan.Feet.STAND, 0, 0) : super.decide(now, s);
        }

        @Override
        protected Attack choose(long now, Senses s) {
            return switch (part) {
                case 0 -> KnightBlows.strong(tuning(), false);
                case 1 -> highSweep();
                case 2 -> KnightBlows.thrust(tuning());
                default -> KnightBlows.chain(tuning(), 3);
            };
        }

        /** The second slash of its chain, alone and with a warning of its own. */
        private Attack highSweep() {
            KnightTuning.Slashes s = tuning().slashes();
            KnightTuning slower = tuning().withSlashes(new KnightTuning.Slashes(s.reach(), s.lunge(), s.step(), s.damage(),
                    s.firstWindup(), HIGH_SWEEP_WARNING, s.recovery(), s.longest(), s.pauseMin(), s.pauseMax(), s.sweep(), s.lock()));
            return Attack.of(KnightBlows.chain(slower, 2).blows().getLast());
        }

        @Override
        public void began(Attack attack, long now) {
            super.began(attack, now);
            part = (part + 1) % PARTS;
        }
    }
}
