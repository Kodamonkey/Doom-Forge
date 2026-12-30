package dev.doomforge.folk.core;

import dev.doomforge.saga.core.Page;
import dev.doomforge.saga.core.Spot;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Who has come back to this world and where each of them lives. That is all there is of them: their body is not saved. Immutable. */
public final class Refuge {
    static final int VERSION = 1;
    private static final String FOLK = "folk";
    public static final Refuge NEW = read(Page.EMPTY);

    /** With all that is not understood here. */
    private final Page whole;
    private final Map<Who, Home> homes;

    private Refuge(Page whole, Map<Who, Home> homes) {
        this.whole = whole;
        this.homes = Collections.unmodifiableMap(homes);
    }

    /** Never fails. */
    public static Refuge read(Page whole) {
        Map<Who, Home> homes = new EnumMap<>(Who.class);
        Page folk = whole.page(FOLK).orElse(Page.EMPTY);
        for (Who who : Who.values()) {
            folk.page(who.id()).ifPresent(page -> Spot.read(page.text("at"))
                    .ifPresent(at -> homes.put(who, new Home(at, page.number("facing", 0)))));
        }
        return new Refuge(whole, homes);
    }

    public Page write() {
        Page folk = whole.page(FOLK).orElse(Page.EMPTY);
        for (Map.Entry<Who, Home> each : homes.entrySet()) {
            String id = each.getKey().id();
            folk = folk.with(id, folk.page(id).orElse(Page.EMPTY).with("at", each.getValue().at().write())
                    .with("facing", each.getValue().facing()));
        }
        return whole.with("version", Math.max(VERSION, whole.number("version", 0))).with(FOLK, folk);
    }

    public Map<Who, Home> homes() { return homes; }

    public Optional<Home> home(Who who) { return Optional.ofNullable(homes.get(who)); }

    /** From now on they live here, wherever they did before. */
    public Refuge settling(Who who, Home home) {
        Map<Who, Home> more = new EnumMap<>(Who.class);
        more.putAll(homes);
        more.put(who, home);
        return new Refuge(whole, more);
    }

    public Refuge leaving(Who who) {
        Map<Who, Home> fewer = new EnumMap<>(Who.class);
        fewer.putAll(homes);
        fewer.remove(who);
        Page folk = whole.page(FOLK).orElse(Page.EMPTY).without(who.id());
        return new Refuge(whole.with(FOLK, folk), fewer);
    }

    @Override
    public boolean equals(Object other) { return other instanceof Refuge refuge && write().equals(refuge.write()); }

    @Override
    public int hashCode() { return write().hashCode(); }

    @Override
    public String toString() { return "Refuge" + write().values(); }
}
