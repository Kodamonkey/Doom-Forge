package dev.doomforge.progress.core;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** What one player has earned, learnt and won, and what is left in their flask. */
public final class ProgressState {
    private final Map<EmberSource, Integer> times = new EnumMap<>(EmberSource.class);
    private final Set<Ability> known = EnumSet.noneOf(Ability.class);
    private final Set<Seal> seals = EnumSet.noneOf(Seal.class);
    private int charges;

    public ProgressState() {}

    /** Cleans anything stored or received: a source never gave more than it can, nor less than nothing. */
    public ProgressState(Map<EmberSource, Integer> times, Collection<Ability> known, Collection<Seal> seals, int charges) {
        times.forEach((source, n) -> this.times.put(source, Math.clamp(n, 0, source.times())));
        this.known.addAll(known);
        this.seals.addAll(seals);
        this.charges = Math.max(0, charges);
    }

    /** Counts it once more and returns the embers it gave: none when it has already given all it had. */
    public int award(EmberSource source) {
        int before = times(source);
        if (before >= source.times()) return 0;
        times.put(source, before + 1);
        return source.embers();
    }

    public int times(EmberSource source) {
        return times.getOrDefault(source, 0);
    }

    /** All the embers ever earned. */
    public int earned() {
        int sum = 0;
        for (Map.Entry<EmberSource, Integer> e : times.entrySet()) {
            sum += e.getKey().embers() * e.getValue();
        }
        return sum;
    }

    /** What is left to spend. Never negative, though the creative button gives more than was earned. */
    public int embers() {
        return Math.max(0, earned() - AbilityTree.cost(known));
    }

    public boolean knows(Ability ability) {
        return known.contains(ability);
    }

    public Set<Ability> known() {
        return Collections.unmodifiableSet(known);
    }

    public Purchase learn(Ability ability) {
        Purchase result = AbilityTree.check(known, embers(), ability);
        if (result == Purchase.OK) {
            known.add(ability);
        }
        return result;
    }

    /** Melts everything down: each ember earned can be spent again. */
    public void melt() {
        known.clear();
    }

    /** Exactly these, whatever they cost. For the creative buttons and the playtest. */
    public void setKnown(Collection<Ability> abilities) {
        known.clear();
        known.addAll(abilities);
    }

    /** False if it was already there. */
    public boolean grant(Seal seal) {
        return seals.add(seal);
    }

    public boolean has(Seal seal) {
        return seals.contains(seal);
    }

    public Set<Seal> seals() {
        return Collections.unmodifiableSet(seals);
    }

    public boolean doorOpen() {
        return seals.size() == Seal.values().length;
    }

    /** Drinks left in the flask, never more than fit now. */
    public int charges(int capacity) {
        return Math.min(charges, capacity);
    }

    public int storedCharges() {
        return charges;
    }

    public void fillFlask(int capacity) {
        charges = capacity;
    }

    /** False, and nothing changes, if it is empty. */
    public boolean drink(int capacity) {
        int left = charges(capacity);
        if (left <= 0) return false;
        charges = left - 1;
        return true;
    }
}
