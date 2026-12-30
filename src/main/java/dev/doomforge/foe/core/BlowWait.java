package dev.doomforge.foe.core;

import java.util.List;

/** How long a blow that lands waits for what the players around it were doing when they saw it land. */
public final class BlowWait {
    /** Whoever is this close to somebody in reach may parry for them. */
    private static final double BESIDE = 4;

    private BlowWait() {}

    /**
     * @param delay   ticks of their connection, already limited
     * @param inReach the blow could hurt them, counting what they may still move
     */
    public record Near(double x, double z, int delay, boolean inReach) {}

    public static int ticks(List<Near> players) {
        List<Near> targets = players.stream().filter(Near::inReach).toList();
        return players.stream().filter(p -> targets.stream().anyMatch(v -> Math.hypot(p.x() - v.x(), p.z() - v.z()) <= BESIDE))
                .mapToInt(Near::delay).max().orElse(0);
    }
}
