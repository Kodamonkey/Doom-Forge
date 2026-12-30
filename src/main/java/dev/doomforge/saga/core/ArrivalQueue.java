package dev.doomforge.saga.core;

import dev.doomforge.progress.core.Seal;
import java.util.Optional;
import java.util.Set;

/** Which {@link Arrival} comes to a player at this rest: one each time, the first that is due. */
public final class ArrivalQueue {
    private ArrivalQueue() {
    }

    /**
     * What decides it.
     *
     * @param delivery what the mod carries, {@link Delivery#NOW}
     * @param chapter  the chapter of the world
     * @param late     {@link Story#late}
     * @param vhalFell whether this player has beaten him
     * @param had      the gifts they have, and those that this server gives to nobody
     * @param caughtUp nothing that was offered to them is waiting: {@link Lessons#caughtUp}
     */
    public record Facts(int delivery, int chapter, boolean late, boolean vhalFell, Set<Seal> seals, Set<Gift> had,
            boolean caughtUp) {
        public Facts {
            seals = Set.copyOf(seals);
            had = Set.copyOf(had);
        }

        /** Nobody is waiting for them at the start of the road any more. */
        boolean missedTheStart() {
            return late || chapter > Story.FIRST;
        }

        /** Nobody reaches Vhal without the three. */
        boolean beaten(Seal seal) {
            return vhalFell || seals.contains(seal);
        }
    }

    public static Optional<Arrival> next(Facts facts) {
        if (!facts.caughtUp()) {
            return Optional.empty();
        }
        for (Arrival arrival : Arrival.values()) {
            if (arrival.due(facts) && !arrival.missing(facts.had(), facts.delivery()).isEmpty()) {
                return Optional.of(arrival);
            }
        }
        return Optional.empty();
    }

    /**
     * Vhal has fallen and there is nothing left of the first chapter to receive, not even what this delivery does not
     * carry yet: for this player, the second one begins.
     */
    public static boolean emptied(Facts facts) {
        if (!facts.vhalFell() || !facts.caughtUp()) {
            return false;
        }
        for (Arrival arrival : Arrival.values()) {
            if (!facts.had().containsAll(arrival.gifts())) return false;
        }
        return true;
    }
}
