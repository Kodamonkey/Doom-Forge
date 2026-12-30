package dev.doomforge.playtest;

import java.lang.reflect.Field;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * With {@code -Pspeed=4} the game of the robot lives four times as fast: as many ticks for every scene, in much less time.
 * Minecraft lets a server hurry but never the game of a player, whose clock is changed here. What goes by the clock on
 * the wall and not by ticks (a slow connection, a measure in milliseconds) plays at its own pace. A moment in which the
 * computer attends to something else lasts more ticks in a hurry: what fails then is played again at the usual pace,
 * and only that counts ({@link Playtest#check}).
 */
final class Pace {
    private static final float USUAL = 20;
    private static final float ASKED = Float.parseFloat(System.getProperty("doomforge.playtest.speed", "1"));

    private static DeltaTracker.Timer usual;
    private static boolean hurrying;

    private Pace() {
    }

    static boolean hurries(Scene scene) {
        return ASKED > 1 && !scene.byTheClock();
    }

    static void keep(Minecraft mc, Scene scene) {
        if (ASKED <= 1) {
            return;
        }
        boolean hurry = hurries(scene);
        MinecraftServer server = mc.getSingleplayerServer();
        float rate = hurry ? USUAL * ASKED : USUAL;
        if (server.tickRateManager().tickrate() != rate) {
            server.execute(() -> server.tickRateManager().setTickRate(rate));
        }
        if (usual == null) {
            // Nobody sees the window: a picture need not wait for the screen, only be there for every tick.
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(Math.clamp(Math.round(USUAL * ASKED / 10) * 20, 120, 250));
        }
        if (hurry != hurrying) {
            hurrying = hurry;
            clock(mc, hurry);
        }
    }

    private static void clock(Minecraft mc, boolean hurry) {
        try {
            Field timer = Minecraft.class.getDeclaredField("timer");
            timer.setAccessible(true);
            if (usual == null) {
                usual = (DeltaTracker.Timer) timer.get(mc);
            }
            timer.set(mc, hurry ? new DeltaTracker.Timer(USUAL * ASKED, Util.getMillis(), millis -> millis) : usual);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
