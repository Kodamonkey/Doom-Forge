package dev.doomforge.foe.core;

import java.util.List;

/** One or more blows in a row. Between two of them there is no rest but the recovery of the first. */
public record Attack(List<Blow> blows) {
    public Attack {
        blows = List.copyOf(blows);
        if (blows.isEmpty()) throw new IllegalArgumentException("an attack without blows");
    }

    public static Attack of(Blow... blows) { return new Attack(List.of(blows)); }

    /** The same, hitting this many times as hard. Only counts for blows with the mob's own damage. */
    public Attack harder(float times) {
        return times == 1 ? this : new Attack(blows.stream().map(b -> b.factor(b.factor() * times)).toList());
    }

    /** Ticks from the start until the first blow lands. */
    public int firstImpact() { return blows.getFirst().windup(); }

    /** Ticks from the start until the last blow can no longer hit. */
    public int lastImpact() {
        int at = 0;
        for (Blow blow : blows) at += blow.length();
        return at - blows.getLast().recovery();
    }
}
