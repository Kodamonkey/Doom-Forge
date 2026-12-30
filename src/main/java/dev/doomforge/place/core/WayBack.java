package dev.doomforge.place.core;

import dev.doomforge.saga.core.Page;
import java.util.Optional;

/**
 * Where a player was when they went into a place, and will be again. One for each place: from some of them another is
 * entered. It is on the travel page of their record from the moment they go in.
 */
public record WayBack(String dimension, double x, double y, double z, float yaw, float pitch) {
    private static final String NAME = "back";
    private static final int PARTS = 6;

    /** Nothing if there is none or it cannot be read. */
    public static Optional<WayBack> from(Page travel, PlaceId place) {
        return travel.page(NAME).flatMap(back -> read(back.text(place.id())));
    }

    public Page to(Page travel, PlaceId place) {
        return travel.with(NAME, travel.page(NAME).orElse(Page.EMPTY).with(place.id(), write()));
    }

    /** Once they are back. */
    public static Page forget(Page travel, PlaceId place) {
        return travel.page(NAME).map(back -> travel.with(NAME, back.without(place.id()))).orElse(travel);
    }

    static Optional<WayBack> read(String text) {
        String[] parts = text.split(" ");
        if (parts.length != PARTS || parts[0].isEmpty()) {
            return Optional.empty();
        }
        double[] numbers = new double[PARTS - 1];
        try {
            for (int i = 0; i < numbers.length; i++) {
                numbers[i] = Double.parseDouble(parts[i + 1]);
                if (!Double.isFinite(numbers[i])) {
                    return Optional.empty();
                }
            }
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
        return Optional.of(new WayBack(parts[0], numbers[0], numbers[1], numbers[2], (float) numbers[3], (float) numbers[4]));
    }

    String write() {
        return dimension + " " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }
}
