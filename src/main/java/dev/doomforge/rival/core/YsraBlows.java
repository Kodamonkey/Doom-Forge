package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;

/** What Ysra does that no other arcanist does. Her body does what each one is about when it lands. */
public final class YsraBlows {
    public static final String FAN = "ysra_fan";
    public static final String DARK = "ysra_dark";

    private YsraBlows() {}

    public static Attack fan(YsraTuning t) {
        return Attack.of(ArcanistBlows.spell(FAN, t.fan().windup(), t.fan().recovery()).lock(1));
    }

    public static Attack dark(YsraTuning t) {
        return Attack.of(ArcanistBlows.spell(DARK, t.dark().windup(), t.dark().recovery()).lock(1));
    }
}
