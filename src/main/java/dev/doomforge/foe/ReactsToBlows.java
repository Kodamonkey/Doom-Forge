package dev.doomforge.foe;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import net.minecraft.server.level.ServerPlayer;

/** A mob that may stop a player's blow. Asked once per blow, on the server, right before the damage. */
public interface ReactsToBlows {
    /**
     * @param weapon the kind of weapon in hand; {@link WeaponKind#NORMAL} for spells
     * @param hit    which hit of the combo, from 0; 0 for anything else
     */
    BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit);

    /** This player has parried a blow of this mob. The common stagger is applied by the caller. */
    default void onParried(ServerPlayer by) {
    }

    /**
     * With the new core, this player has dashed out of an unstoppable blow of this mob at the last moment. The common
     * stagger is applied by the caller.
     *
     * @param posture what it takes from whoever has any
     */
    default void onStepped(ServerPlayer by, float posture) {
    }

    /** Asked right after it has stopped something thrown: the share of its damage that enters all the same, from 0 to 1. */
    default float letsThrough() {
        return 0;
    }

    /** Whether what it has just stopped falls apart against it instead of going on its way. */
    default boolean undoes(BlowKind kind) {
        return false;
    }
}
