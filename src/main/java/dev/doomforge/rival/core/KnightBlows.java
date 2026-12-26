package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import java.util.ArrayList;
import java.util.List;

/** The blows of a knight, made from its numbers. The ids name their poses. */
public final class KnightBlows {
    /** From its right shoulder down to its left. */
    public static final String SLASH_1 = "knight_slash_1";
    /** Back from the left, level. */
    public static final String SLASH_2 = "knight_slash_2";
    /** Straight down with both hands. */
    public static final String SLASH_3 = "knight_slash_3";
    /** Green: the sword held far behind, and a cut as wide as it is. */
    public static final String STRONG = "knight_strong";
    /** Red: the point drawn back at the hip, and a thrust with all its weight. */
    public static final String THRUST = "knight_thrust";
    /** A short jab with the pommel hand forward. */
    public static final String JAB = "knight_jab";
    /** What follows its parry: a rising cut. */
    public static final String REPLY = "knight_reply";
    /** Ticks before the impact at which its direction is fixed. */
    private static final int LOCK = 2;

    private KnightBlows() {}

    /** So many slashes in a row. The third pose comes last, and longer chains go back and forth before it. */
    public static Attack chain(KnightTuning t, int slashes) {
        KnightTuning.Slashes s = t.slashes();
        List<Blow> blows = new ArrayList<>();
        for (int i = 0; i < slashes; i++) {
            boolean last = i == slashes - 1;
            String id = last && i >= 2 ? SLASH_3 : i % 2 == 0 ? SLASH_1 : SLASH_2;
            Blow blow = Blow.of(id, i == 0 ? s.firstWindup() : s.nextWindup(), last ? s.recovery() : 0, s.reach())
                    .damage(s.damage()).advance(i == 0 ? s.lunge() : s.step()).lock(LOCK);
            blows.add(id.equals(SLASH_2) ? blow.shape(blow.shape().above(s.sweep())) : blow);
        }
        return new Attack(blows);
    }

    public static Attack strong(KnightTuning t, boolean slow) {
        KnightTuning.Strong s = t.strong();
        return Attack.of(Blow.of(STRONG, slow ? s.slow() : s.quick(), s.recovery(), t.slashes().reach() + 0.2)
                .shape(BlowShape.cone(t.slashes().reach() + 0.2, 120)).power(BlowPower.STRONG).damage(s.damage())
                .advance(t.slashes().lunge()).lock(LOCK));
    }

    /** Narrow and long: any step aside is enough. */
    public static Attack thrust(KnightTuning t) {
        KnightTuning.Strong s = t.strong();
        return Attack.of(Blow.of(THRUST, s.redWindup(), s.redRecovery(), t.slashes().reach() + 0.6)
                .shape(BlowShape.line(t.slashes().reach() + 0.6, 0.9)).power(BlowPower.UNSTOPPABLE).damage(s.redDamage())
                .advance(t.slashes().lunge()).lock(4));
    }

    public static Attack jab(KnightTuning t) {
        KnightTuning.Punish p = t.punish();
        return Attack.of(Blow.of(JAB, p.windup(), p.recovery(), t.slashes().reach()).damage(p.damage())
                .advance(t.slashes().lunge()).lock(LOCK));
    }

    public static Attack reply(KnightTuning t) {
        return Attack.of(Blow.of(REPLY, t.shine().replyWindup(), t.slashes().recovery(), t.slashes().reach())
                .damage(t.slashes().damage()).advance(t.slashes().step()).lock(LOCK));
    }
}
