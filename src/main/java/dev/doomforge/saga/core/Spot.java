package dev.doomforge.saga.core;

import java.util.Optional;

/** A block of some dimension, as it is written: {@code minecraft:overworld 88 63 376}. */
public record Spot(String dimension, int x, int y, int z) {
    private static final int PARTS = 4;

    public static Optional<Spot> read(String text) {
        String[] parts = text.split(" ");
        if (parts.length != PARTS || parts[0].isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Spot(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3])));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public String write() {
        return dimension + " " + x + " " + y + " " + z;
    }
}
