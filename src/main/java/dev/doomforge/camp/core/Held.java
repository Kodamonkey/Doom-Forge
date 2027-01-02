package dev.doomforge.camp.core;

import dev.doomforge.saga.core.Page;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The bastion that is held now: who of them still stands and what they brought. Their bodies come and go with whoever is near;
 * this is what is true. Immutable.
 *
 * @param at       the block in its middle, as Minecraft packs it
 * @param settled  they have moved in: until then only the place is chosen, and what follows is empty
 * @param seed     of its drawing; @param quarters how far that is turned
 */
public record Held(long at, boolean settled, long seed, int quarters, boolean rung, List<Holder> holders, List<Put> own) {
    public enum Fate {
        STANDS,
        /** Nobody had been found out by it. */
        FELL_UNSEEN,
        FELL_OPEN,
        /** There was no room for it. */
        EMPTY
    }

    /** @param health that it has left; 0, all of it */
    public record Holder(Post.Duty duty, Fate fate, float health) {
        public static Holder of(Post.Duty duty) { return new Holder(duty, Fate.STANDS, 0); }

        public boolean stands() { return fate == Fate.STANDS; }

        private String write() { return duty + ":" + fate + ":" + health; }

        private static Optional<Holder> read(String text) {
            String[] parts = text.split(":");
            try {
                return Optional.of(new Holder(Post.Duty.valueOf(parts[0]), Fate.valueOf(parts[1]), Float.parseFloat(parts[2])));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException damaged) {
                return Optional.empty();
            }
        }
    }

    /** One of the blocks that they brought, in the world. */
    public record Put(long at, Own.Thing thing) {
        String write() { return thing + ":" + at; }

        static Optional<Put> read(String text) {
            String[] parts = text.split(":");
            try {
                return Optional.of(new Put(Long.parseLong(parts[1]), Own.Thing.valueOf(parts[0])));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException damaged) {
                return Optional.empty();
            }
        }
    }

    public Held {
        holders = List.copyOf(holders);
        own = List.copyOf(own);
    }

    static Held chosen(long at) { return new Held(at, false, 0, 0, false, List.of(), List.of()); }

    public Held settled(long seed, int quarters, List<Holder> holders, List<Put> own) {
        return new Held(at, true, seed, quarters, false, holders, own);
    }

    Held without(long put) { return new Held(at, settled, seed, quarters, rung, holders, own.stream().filter(o -> o.at() != put).toList()); }

    private Held with(int which, Holder now) {
        if (!holders.get(which).stands()) {
            return this; // The dead stay dead.
        }
        List<Holder> all = new ArrayList<>(holders);
        all.set(which, now);
        return new Held(at, settled, seed, quarters, rung, all, own);
    }

    public Held fell(int which, boolean unseen) {
        return with(which, new Holder(holders.get(which).duty(), unseen ? Fate.FELL_UNSEEN : Fate.FELL_OPEN, 0));
    }

    public Held emptied(int which) { return with(which, new Holder(holders.get(which).duty(), Fate.EMPTY, 0)); }

    public Held hurt(int which, float health) { return with(which, new Holder(holders.get(which).duty(), Fate.STANDS, health)); }

    /** The bell: so many more, once. */
    public Held rang(int calls) {
        if (rung) {
            return this;
        }
        List<Holder> all = new ArrayList<>(holders);
        for (int i = 0; i < calls; i++) {
            all.add(Holder.of(Post.Duty.RESERVE));
        }
        return new Held(at, settled, seed, quarters, true, all, own);
    }

    public boolean finished() { return settled && holders.stream().noneMatch(Holder::stands); }

    /** Empty while somebody stands, and if there was nobody to beat. */
    public Optional<Outcome> outcome() {
        long unseen = holders.stream().filter(h -> h.fate() == Fate.FELL_UNSEEN).count();
        long open = holders.stream().filter(h -> h.fate() == Fate.FELL_OPEN).count();
        if (!finished() || unseen + open == 0) {
            return Optional.empty();
        }
        return Optional.of(unseen == 0 ? Outcome.FRONT : open == 0 && !rung ? Outcome.SHADOW : Outcome.MIXED);
    }

    Page write() {
        return Page.EMPTY.with("at", Long.toString(at)).with("settled", settled).with("seed", Long.toString(seed)).with("quarters", quarters)
                .with("rung", rung).with("holders", holders.stream().map(Holder::write).toList()).with("own", own.stream().map(Put::write).toList());
    }

    static Optional<Held> read(Page page) {
        try {
            return Optional.of(new Held(Long.parseLong(page.text("at")), page.flag("settled"), Long.parseLong(page.text("seed")), page.number("quarters", 0),
                    page.flag("rung"), page.names("holders").stream().flatMap(h -> Holder.read(h).stream()).toList(),
                    page.names("own").stream().flatMap(p -> Put.read(p).stream()).toList()));
        } catch (NumberFormatException damaged) {
            return Optional.empty();
        }
    }
}
