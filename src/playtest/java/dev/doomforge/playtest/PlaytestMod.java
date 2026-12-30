package dev.doomforge.playtest;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = "doomforge_playtest", dist = Dist.CLIENT)
public final class PlaytestMod {
    public PlaytestMod(IEventBus modBus) {
        StandIn.register(modBus);
        Passerby.register(modBus);
        if (ArenaHost.WANTED) {
            new ArenaHost();
        } else {
            play(modBus);
        }
    }

    private static void play(IEventBus modBus) {
        Playtest play = new Playtest();
        if (!Pair.SECOND) {
            play.forgetReport();
        }
        if (Pair.FIRST || Pair.SECOND) {
            PairProbe.register(modBus);
        }
        // First, because real keys arrive before the tick starts and the mod reads them at its beginning.
        Runnable tick = Pair.SECOND ? new Guest(play)::tick : play::tick;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ClientTickEvent.Pre e) -> tick.run());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> play.waitForPlayer(e.getServer()));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> play.frame());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlaySoundEvent e) -> play.sound(e));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> play.turnCamera(e));
        // Whoever uses the computer meanwhile moves the real mouse. This sensitivity makes the game multiply it by nothing.
        NeoForge.EVENT_BUS.addListener((CalculatePlayerTurnEvent e) -> e.setMouseSensitivity(-1.0 / 3));
        // Last: an orbit has the last word over the mod's own camera.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,
                (CalculateDetachedCameraDistanceEvent e) -> play.placeCamera(e));
    }
}
