package dev.doomforge.grave;

import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/** What a place or an enemy has to say about the tombstones of those who fall there. See {@link GraveRules}. */
public interface GraveRule {
    /**
     * Another place for the tombstone, in any dimension, or null to leave it where it was going to be. For
     * a boss room: its edge, so that the player can get their things before the fight.
     */
    @Nullable
    default GraveSpot place(ServerPlayer dead, DamageSource cause, GraveSpot proposed) {
        return null;
    }

    /** The name of whoever killed them and now waits for them to come back, or null. */
    @Nullable
    default Component waiting(ServerPlayer dead, DamageSource cause) {
        return null;
    }
}
