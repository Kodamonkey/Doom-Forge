package dev.doomforge.foe;

import net.minecraft.world.entity.LivingEntity;

/** Leaves somebody defenceless: they reel, and with the new core a click is a critical on them. Server side. */
public final class Open {
    private Open() {
    }

    /** @param byParry a parry did it, and whoever parried may ask for the critical before they hear of it */
    public static void set(LivingEntity enemy, int ticks, boolean byParry) {
        Stagger.apply(enemy, ticks);
        Stagger.open(enemy, byParry);
    }
}
