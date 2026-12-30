package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import java.util.List;

/** What Oren does that no other knight does. The ids name its poses. */
public final class OrenBlows {
    /** Third of the four: he turns with the sword and brings it up from the ground. */
    public static final String RISING = "oren_rising";
    /** Last of the four: held over his head for longer than whoever counts expects. */
    public static final String LAST = "oren_last";
    /** The sword goes into the ground. */
    public static final String OATH = "oren_oath";
    /** What runs along the ground from it. */
    public static final String SHOCK = "oren_shock";
    private static final int LOCK = 2;

    private OrenBlows() {}

    public static Attack four(OrenTuning t) {
        KnightTuning.Slashes s = t.knight().slashes();
        Blow second = slash(KnightBlows.SLASH_2, s, s.nextWindup(), s.step());
        return new Attack(List.of(slash(KnightBlows.SLASH_1, s, s.firstWindup(), s.lunge()),
                second.shape(second.shape().above(s.sweep())),
                slash(RISING, s, s.nextWindup() + 1, s.step()),
                Blow.of(LAST, t.four().lastWindup(), t.four().recovery(), s.reach() + 0.2).damage(t.four().lastDamage())
                        .advance(s.step()).lock(LOCK)));
    }

    private static Blow slash(String id, KnightTuning.Slashes s, int windup, double advance) {
        return Blow.of(id, windup, 0, s.reach()).damage(s.damage()).advance(advance).lock(LOCK);
    }

    /** It hurts nobody by itself: the shock does, and it begins when this lands. */
    public static Attack oath(OrenTuning t) {
        return Attack.of(Blow.of(OATH, t.oath().windup(), t.oath().recovery(), 0).shape(BlowShape.none())
                .power(BlowPower.UNSTOPPABLE).advance(0).lock(1));
    }

    /** Never started: it is only who hurts whoever the shock touches. */
    public static Blow shock(OrenTuning t) {
        return Blow.of(SHOCK, 1, 0, 0).shape(BlowShape.none()).power(BlowPower.UNSTOPPABLE).damage(t.oath().damage());
    }
}
