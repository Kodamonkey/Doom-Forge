package dev.doomforge.compat.epicfight;

import java.util.function.BooleanSupplier;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Keeps players out of Epic Fight's battle mode while DoomForge's own combat is on (common code).
 * Uses Epic Fight's own hooks and asks each time, so turning the combat off gives the mode back.
 */
public final class EpicFightSilencer {
    private EpicFightSilencer() {
    }

    /** Call once, at mod construction. The ids are explicit: without one, Epic Fight derives a shared name. */
    public static void register(BooleanSupplier combatOn) {
        EpicFightEventHooks.Player.TICK_EPICFIGHT_MODE.registerEvent(event -> {
            if (combatOn.getAsBoolean()) {
                event.cancel();
            }
        }, "doomforge:combat_mode_tick", 0);
        // Only the way in. Epic Fight itself uses the change to VANILLA to take the player out.
        EpicFightEventHooks.Player.TOGGLE_MODE.registerEvent(event -> {
            if (combatOn.getAsBoolean() && event.getPlayerMode() == PlayerPatch.PlayerMode.EPICFIGHT) {
                event.cancel();
            }
        }, "doomforge:combat_mode_toggle", 0);
    }
}
