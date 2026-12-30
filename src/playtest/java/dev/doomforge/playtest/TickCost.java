package dev.doomforge.playtest;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.Locale;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What the ticks of the server take by themselves: what its thread works, and what it waits for somebody else. A tick
 * may last longer for other reasons, and those are left out: the robot, which makes the server wait for the player's
 * game; other programs, which leave the thread ready but without a processor; and Minecraft, which saves the world in
 * one tick every five minutes.
 */
final class TickCost {
    private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();
    private long began;
    private double before;
    private boolean saves;
    private volatile boolean on;
    private volatile int counted;
    private volatile double worst;
    private volatile double longest;
    private volatile double longestSave;

    TickCost() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Pre e) -> begins()); // The robot has waited already.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerTickEvent.Post e) -> ends());
        NeoForge.EVENT_BUS.addListener((LevelEvent.Save e) -> saves = true);
    }

    /** From now on. On the server, like all of this. */
    void clear() {
        threads.setThreadContentionMonitoringEnabled(true);
        on = true;
        began = 0;
        counted = 0;
        worst = 0;
        longest = 0;
        longestSave = 0;
    }

    private void begins() {
        if (!on) {
            return;
        }
        saves = false;
        before = spent();
        began = System.nanoTime();
    }

    private void ends() {
        if (!on || began == 0) {
            return;
        }
        double lasted = (System.nanoTime() - began) / 1.0E6;
        double own = spent() - before;
        if (saves) {
            longestSave = Math.max(longestSave, lasted);
            return;
        }
        counted++;
        worst = Math.max(worst, own);
        longest = Math.max(longest, lasted);
    }

    /** Milliseconds that this thread has worked or has waited for another one, since it exists. */
    private double spent() {
        ThreadInfo now = threads.getThreadInfo(Thread.currentThread().threadId());
        return threads.getCurrentThreadCpuTime() / 1.0E6 + now.getBlockedTime() + now.getWaitedTime();
    }

    int counted() {
        return counted;
    }

    double worst() {
        return worst;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%d ticks, the worst takes %.0f ms by itself; the longest lasts %.0f ms, and %.0f ms one that saves the world",
                counted, worst, longest, longestSave);
    }
}
