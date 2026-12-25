package dev.doomforge.progress;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;

/**
 * Minecraft writes a changed chunk within seconds, but players and the lists of the world only every five minutes. If
 * the game dies in between, something that can be won only once is gone from the land and nobody has it.
 */
public final class WorldSaves {
    private WorldSaves() {
    }

    /** One more of the usual saves, once this tick is over: what is being done now has to be complete in it. */
    public static void soon(MinecraftServer server) {
        // Not execute(): on this same thread it would run at once.
        server.tell(new TickTask(server.getTickCount(), () -> server.saveEverything(true, false, false)));
    }
}
