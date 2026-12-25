package dev.doomforge.deep;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Somebody has beaten the last smith. Everyone who fought and stands in the hall when he falls has won.
 *
 * @param echo  how many times he had been beaten when the fight began: 0 the first time
 * @param drank whether they drank from their flask during the fight
 */
public record DeepVictory(ServerPlayer player, int echo, boolean drank) {
    private static final List<Consumer<DeepVictory>> LISTENERS = new CopyOnWriteArrayList<>();

    /** For other parts of the mod. Register once, while the mod loads. */
    public static void listen(Consumer<DeepVictory> listener) {
        LISTENERS.add(listener);
    }

    void tell() {
        LISTENERS.forEach(l -> l.accept(this));
    }
}
