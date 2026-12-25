package dev.doomforge.path.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** The places a player has come near to, for their map. Immutable, and never more than {@link #MOST}. */
public record KnownPlaces(List<Known> all) {
    public static final int MOST = 64;
    public static final KnownPlaces NONE = new KnownPlaces(List.of());

    /** @param cleared there is nothing left to do there */
    public record Known(PlaceKind kind, int x, int y, int z, boolean cleared) {
        private Known with(boolean now) { return now == cleared ? this : new Known(kind, x, y, z, now); }

        boolean samePlace(Known other) { return kind == other.kind && x == other.x && y == other.y && z == other.z; }
    }

    /** Whatever was stored twice or is too much is left out, the cleared and the oldest first. */
    public KnownPlaces {
        List<Known> kept = new ArrayList<>();
        for (Known place : all) {
            if (kept.stream().noneMatch(place::samePlace)) kept.add(place);
        }
        while (kept.size() > MOST) {
            int out = 0;
            for (int i = 0; i < kept.size(); i++) {
                if (kept.get(i).cleared) {
                    out = i;
                    break;
                }
            }
            kept.remove(out);
        }
        all = List.copyOf(kept);
    }

    /** The same object if it was already there. */
    public KnownPlaces with(Known place) {
        if (all.stream().anyMatch(place::samePlace)) return this;
        List<Known> more = new ArrayList<>(all);
        more.add(place);
        return new KnownPlaces(more);
    }

    /** Asks again about each one. The same object if nothing has changed. */
    public KnownPlaces look(Predicate<Known> cleared) {
        List<Known> now = all.stream().map(p -> p.with(cleared.test(p))).toList();
        return now.equals(all) ? this : new KnownPlaces(now);
    }
}
