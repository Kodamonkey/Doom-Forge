package dev.doomforge.foe.core;

import java.util.List;

/**
 * One or more blows in a row. Between two of them there is no rest but the recovery of the first.
 *
 * @param firm a parry does not cut it before its last blow: each of them has to be answered
 */
public record Attack(List<Blow> blows, boolean firm) {
    public Attack {
        blows = List.copyOf(blows);
        if (blows.isEmpty()) throw new IllegalArgumentException("an attack without blows");
    }

    public Attack(List<Blow> blows) { this(blows, false); }

    public static Attack of(Blow... blows) { return new Attack(List.of(blows)); }

    /** The same, hitting this many times as hard. Only counts for blows with the mob's own damage. */
    public Attack harder(float times) {
        return times == 1 ? this : new Attack(blows.stream().map(b -> b.factor(b.factor() * times)).toList(), firm);
    }

    public Attack firmly() { return new Attack(blows, true); }

    /** Whether it goes on although somebody parries its blow number {@code index}, from 0. */
    public boolean holds(int index) { return firm && index < last(); }

    /** The first blow that means it. */
    public Blow opener() { return blows.stream().filter(b -> !b.isFeint()).findFirst().orElse(blows.getFirst()); }

    /** The last one that does. */
    private int last() {
        for (int i = blows.size() - 1; i > 0; i--) {
            if (!blows.get(i).isFeint()) return i;
        }
        return 0;
    }

    /** Ticks from the start until the first blow lands. */
    public int firstImpact() {
        Blow first = opener();
        int at = 0;
        for (Blow blow : blows) {
            if (blow == first) break;
            at += blow.length();
        }
        return at + first.windup();
    }

    /** Ticks from the start until the last blow can no longer hit. */
    public int lastImpact() {
        int at = 0;
        int last = last();
        for (int i = 0; i <= last; i++) at += blows.get(i).length();
        return at - blows.get(last).recovery();
    }
}
