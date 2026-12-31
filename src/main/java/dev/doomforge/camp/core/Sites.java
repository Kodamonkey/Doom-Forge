package dev.doomforge.camp.core;

import java.util.Collection;
import java.util.Comparator;
import java.util.OptionalLong;
import java.util.function.Predicate;

/** Which of the beaten bastions is held next. */
public final class Sites {
    /** A forge that burns this near, a bed or a village: somebody lives there. */
    public static final int FORGE = 96;
    public static final int BED = 48;
    public static final int VILLAGE = 64;

    /** @param away from where one of the players last rested; @param lived somebody lives near; @param inside or within its walls */
    public record Site(long at, double away, boolean lived, boolean inside) {}

    private Sites() {}

    /** The nearest far from everybody's home; if there is none, the nearest that is nobody's home itself. */
    public static OptionalLong choose(Collection<Site> sites) {
        OptionalLong quiet = nearest(sites, site -> !site.lived());
        return quiet.isPresent() ? quiet : nearest(sites, site -> !site.inside());
    }

    private static OptionalLong nearest(Collection<Site> sites, Predicate<Site> which) {
        return sites.stream().filter(which).min(Comparator.comparingDouble(Site::away).thenComparingLong(Site::at)).stream()
                .mapToLong(Site::at).findFirst();
    }
}
