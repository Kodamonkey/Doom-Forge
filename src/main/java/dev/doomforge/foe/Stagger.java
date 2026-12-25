package dev.doomforge.foe;

import net.minecraft.world.entity.LivingEntity;

/** Leaves someone unable to move or attack for a moment (fights design, 7.3). Server side. */
public final class Stagger {
    private Stagger() {
    }

    /** Also cuts whatever blow it was making. A longer stagger already running is kept. */
    public static void apply(LivingEntity target, int ticks) {
    }

    public static boolean active(LivingEntity target) {
        return false;
    }
}
