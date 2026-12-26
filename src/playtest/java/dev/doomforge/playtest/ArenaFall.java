package dev.doomforge.playtest;

import net.minecraft.client.player.LocalPlayer;

/** Gets whoever falls in the arena up again by themselves, as soon as Minecraft would let them press its button. */
final class ArenaFall {
    static final int DOWN_TICKS = 20;

    private int down;

    /** Once a client tick. */
    void tick(LocalPlayer player) {
        if (player == null || !player.isDeadOrDying()) {
            down = 0;
        } else if (++down == DOWN_TICKS) {
            player.respawn();
        }
    }
}
