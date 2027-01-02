package dev.doomforge.camp.core;

import dev.doomforge.saga.core.Page;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * What a world remembers of its held bastions: which are over and how, which one is held now and when the next one will be.
 * Two times are told: that of the sun, which beds and commands move, and that of the game, which goes on when it stands still.
 * Immutable.
 *
 * @param known    beaten bastions it has already seen; null before the first look
 * @param over     how each one ended; "" if nobody was there to beat
 * @param leaves   what the last ones brought and nobody has taken away yet
 * @param rest     all that was on the disk
 */
public record CampLog(Set<Long> known, Map<Long, String> over, Optional<Held> held, Optional<Due> due, List<Held.Put> leaves, Page rest) {
    public static final CampLog NEW = new CampLog(null, Map.of(), Optional.empty(), Optional.empty(), List.of(), Page.EMPTY);
    private static final long DAY = 24000;
    private static final int BETWEEN = 3;

    /** When either of the two comes. */
    record Due(long sun, long game) {
        static Due in(long ticks, long sun, long game) { return new Due(sun + ticks, game + ticks); }

        boolean passed(long sun, long game) { return sun >= this.sun || game >= this.game; }

        Due orLater(Due other) { return new Due(Math.max(sun, other.sun), Math.max(game, other.game)); }
    }

    public CampLog {
        known = known == null ? null : Set.copyOf(known);
        over = Map.copyOf(over);
        leaves = List.copyOf(leaves);
    }

    /** Of the beaten ones, those that were never held. */
    public Set<Long> free(Collection<Long> beaten) {
        Set<Long> free = new TreeSet<>(beaten);
        free.removeAll(over.keySet());
        held.ifPresent(h -> free.remove(h.at()));
        return free;
    }

    /** Before asking anything else. Those that were beaten before the first look wait for the next dawn; from then on, each a day. */
    public CampLog looks(Collection<Long> beaten, long sun, long game) {
        Set<Long> now = new HashSet<>(beaten);
        if (known != null) {
            now.addAll(known);
            if (now.equals(known)) {
                return this;
            }
        }
        boolean waited = known != null && !free(known).isEmpty();
        Optional<Due> next = due;
        if (!waited && !free(beaten).isEmpty()) {
            Due first = Due.in(known == null ? DAY - Math.floorMod(sun, DAY) : DAY, sun, game);
            next = Optional.of(due.map(first::orLater).orElse(first));
        }
        return new CampLog(now, over, held, next, leaves, rest);
    }

    public boolean due(Collection<Long> beaten, long sun, long game) {
        return held.isEmpty() && due.isPresent() && due.get().passed(sun, game) && !free(beaten).isEmpty();
    }

    public CampLog holds(long at) { return with(Held.chosen(at)); }

    /** They do not go there after all: it is free again, as if it had never been chosen. */
    public CampLog spares() { return new CampLog(known, over, Optional.empty(), due, leaves, rest); }

    public CampLog with(Held now) { return new CampLog(known, over, Optional.of(now), due, leaves, rest); }

    /** They are gone from there for good, whoever saw to it. */
    public CampLog over(long sun, long game) {
        return held.map(h -> {
            Map<Long, String> all = new LinkedHashMap<>(over);
            all.put(h.at(), h.outcome().map(Outcome::name).orElse(""));
            List<Held.Put> left = new ArrayList<>(leaves);
            left.addAll(h.own());
            return new CampLog(known, all, Optional.empty(), Optional.of(Due.in(BETWEEN * DAY, sun, game)), left, rest);
        }).orElse(this);
    }

    public CampLog leaving(List<Held.Put> still) { return new CampLog(known, over, held, due, still, rest); }

    /** Somebody has put a block of their own there: whatever it is, it does not go with them. */
    public CampLog claimed(long at) {
        if (Stream.concat(leaves.stream(), held.stream().flatMap(h -> h.own().stream())).noneMatch(put -> put.at() == at)) {
            return this;
        }
        return new CampLog(known, over, held.map(h -> h.without(at)), due, leaves.stream().filter(put -> put.at() != at).toList(), rest);
    }

    public Optional<Outcome> outcome(long at) { return outcome(over.get(at)); }

    private static Optional<Outcome> outcome(String name) {
        for (Outcome each : Outcome.values()) {
            if (each.name().equals(name)) {
                return Optional.of(each);
            }
        }
        return Optional.empty();
    }

    public Page write() {
        Page page = rest.with("leaves", leaves.stream().map(Held.Put::write).toList());
        if (known != null) {
            page = page.with("known", known.stream().sorted().map(String::valueOf).toList());
        }
        // An empty text is as good as none on a page.
        page = page.with("over", over.entrySet().stream().map(e -> e.getKey() + ":" + e.getValue()).sorted().toList());
        page = held.isPresent() ? page.with("held", held.get().write()) : page.without("held");
        return due.isPresent() ? page.with("due", due.get().sun() + ":" + due.get().game()) : page.without("due");
    }

    public static CampLog read(Page page) {
        Map<Long, String> over = new LinkedHashMap<>();
        for (String text : page.names("over")) {
            int colon = text.indexOf(':');
            number(colon < 0 ? "" : text.substring(0, colon)).ifPresent(at -> over.put(at, text.substring(colon + 1)));
        }
        Set<Long> known = !page.hasList("known") ? null : new HashSet<>();
        if (known != null) {
            page.names("known").forEach(text -> number(text).ifPresent(known::add));
        }
        String[] due = page.text("due").split(":");
        Optional<Due> next = due.length != 2 ? Optional.empty() : number(due[0]).flatMap(sun -> number(due[1]).map(game -> new Due(sun, game)));
        Page rest = page.without("over").without("known").without("held").without("due").without("leaves");
        return new CampLog(known, over, page.page("held").flatMap(Held::read), next,
                page.names("leaves").stream().flatMap(p -> Held.Put.read(p).stream()).toList(), rest);
    }

    private static Optional<Long> number(String text) {
        try {
            return Optional.of(Long.parseLong(text));
        } catch (NumberFormatException damaged) {
            return Optional.empty();
        }
    }
}
