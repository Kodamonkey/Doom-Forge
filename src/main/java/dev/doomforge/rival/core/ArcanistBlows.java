package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;

/**
 * What an arcanist casts, made from its numbers. The spells hurt nobody by themselves: its body casts them when they
 * land. The ids name their poses.
 */
public final class ArcanistBlows {
    public static final String BOLT = "arcanist_bolt";
    /** The same with both hands and for twice as long. */
    public static final String CHARGED = "arcanist_charged";
    public static final String REPULSION = "arcanist_repulsion";
    public static final String PALM = "arcanist_palm";

    /**
     * A spell hurts nobody by its shape, but whoever makes a blow gives it up when its target is too far beyond its
     * reach. So this is as far as a bolt flies.
     */
    private static final BlowShape FAR = new BlowShape(BlowShape.Kind.NONE, 40, 0, BlowShape.WHOLE_BODY);

    private ArcanistBlows() {}

    public static Attack bolt(ArcanistTuning t) {
        return Attack.of(spell(BOLT, t.bolts().windup(), t.bolts().recovery()).lock(1));
    }

    public static Attack charged(ArcanistTuning t) {
        return Attack.of(spell(CHARGED, t.bolts().chargedWindup(), t.bolts().chargedRecovery()).lock(1));
    }

    public static Attack repulsion(ArcanistTuning t) {
        return Attack.of(spell(REPULSION, t.repulsion().windup(), t.repulsion().recovery()));
    }

    public static Attack palm(ArcanistTuning t) {
        ArcanistTuning.Palm p = t.palm();
        return Attack.of(Blow.of(PALM, p.windup(), p.recovery(), p.reach()).damage(p.damage()).advance(0.4).lock(2));
    }

    /** A blow of magic that does nothing by itself when it lands. */
    public static Blow spell(String id, int windup, int recovery) {
        return Blow.of(id, windup, recovery, 0).shape(FAR).power(BlowPower.MAGIC).advance(0);
    }
}
