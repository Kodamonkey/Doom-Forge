package dev.doomforge.saga.core;

import dev.doomforge.progress.core.Seal;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * What reaches a player at the forges because they did not live it, in the order of a new game. An arrival is over when
 * the player has all that it brings, and nothing else says so: the list is never saved, it is told again from what they
 * have. A later delivery may put new ones wherever they belong.
 */
public enum Arrival {
    ZARZA(Set.of(Gift.LOOSE_BODY, Gift.SILENT_STRIKE), ArrivalQueue.Facts::missedTheStart),
    YESCA(Set.of(Gift.BREATH), ArrivalQueue.Facts::missedTheStart),
    /** What Oren owes to whoever beat him. Calamo brings it once he exists. */
    CALAMO(Set.of(Gift.BREAK), facts -> facts.beaten(Seal.OREN)),
    /** Oren, Ysra and Gorm at their fire, once Vhal has fallen. */
    THREE_CHAIRS(Set.of(Gift.FAREWELL, Gift.WALL_RUN, Gift.FOOTHOLD), ArrivalQueue.Facts::vhalFell),
    /** While Vhal lives, what each guardian owes comes by itself. */
    YSRA(Set.of(Gift.WALL_RUN), facts -> facts.beaten(Seal.YSRA)),
    GORM(Set.of(Gift.FOOTHOLD), facts -> facts.beaten(Seal.GORM));

    private final Set<Gift> gifts;
    private final Predicate<ArrivalQueue.Facts> due;

    Arrival(Set<Gift> gifts, Predicate<ArrivalQueue.Facts> due) {
        this.gifts = gifts;
        this.due = due;
    }

    boolean due(ArrivalQueue.Facts facts) { return due.test(facts); }

    /** All that it brings, had already or not, built or not. */
    public Set<Gift> gifts() { return gifts; }

    /** What of it a player lacks and can be given in this delivery. */
    public Set<Gift> missing(Set<Gift> had, int delivery) {
        Set<Gift> missing = EnumSet.noneOf(Gift.class);
        for (Gift gift : gifts) {
            if (gift.delivery() <= delivery && !had.contains(gift)) missing.add(gift);
        }
        return missing;
    }
}
