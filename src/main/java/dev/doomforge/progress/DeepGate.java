package dev.doomforge.progress;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The door of the Deep Forge, behind "Descend" at any lit forge. The forge checks the three seals; the rest is
 * up to whoever is behind the door. This one, until somebody builds it, never opens.
 */
public interface DeepGate {
    /** Both sides: one line about what waits below, for the screen. */
    default Component invitation(Player player) {
        return Component.translatable("screen.doomforge.descend.below");
    }

    /** Server: why it does not open for this player now, or nothing if it does. */
    default Optional<Component> refusal(ServerPlayer player) {
        return Optional.of(Component.translatable("refused.doomforge.gate_asleep"));
    }

    /** Server: takes them down. Only called with the three seals and no refusal. */
    default void descend(ServerPlayer player) {
    }
}
