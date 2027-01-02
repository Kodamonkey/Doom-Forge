package dev.doomforge.camp;

import dev.doomforge.candle.CandleSergeant;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

/** The places that the soldiers of the candle hold. */
public final class CampModule {
    private CampModule() {
    }

    /** Called once by {@code DoomForge}. */
    public static void register() {
        CandleSergeant.answerBells(Camps::onBell);
        NeoForge.EVENT_BUS.addListener(Camps::onServerTick);
        NeoForge.EVENT_BUS.addListener(Camps::onServerStopping);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Camps::onDeath);
        NeoForge.EVENT_BUS.addListener(Camps::onNaturalSpawn);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Camps::onPlaced);
    }
}
