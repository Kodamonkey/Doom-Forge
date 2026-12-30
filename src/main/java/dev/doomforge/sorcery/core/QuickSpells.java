package dev.doomforge.sorcery.core;

import java.util.Arrays;

/** The spells of the two quick keys. Never the same on both. */
public record QuickSpells(Spell first, Spell second) {
    public static final QuickSpells USUAL = new QuickSpells(Spell.BOLT, Spell.REPULSION);
    /** No key casts it. */
    public static final int NONE = -1;

    /** As they are kept: each by its name, or empty while the player has chosen nothing. */
    public static QuickSpells of(String first, String second) {
        Spell one = named(first, USUAL.first);
        Spell two = named(second, USUAL.second);
        return one == two ? USUAL : new QuickSpells(one, two);
    }

    private static Spell named(String name, Spell usual) {
        return Arrays.stream(Spell.values()).filter(s -> nameOf(s).equals(name)).findFirst().orElse(usual);
    }

    private static String nameOf(Spell spell) { return spell.name().toLowerCase(java.util.Locale.ROOT); }

    /** @param key from 0 */
    public Spell at(int key) { return key == 0 ? first : second; }

    public String name(int key) { return nameOf(at(key)); }

    /** Which key casts it, or {@link #NONE}. */
    public int keyOf(Spell spell) { return spell == first ? 0 : spell == second ? 1 : NONE; }

    /** With that spell on that key. If it was on the other one, they change places. */
    public QuickSpells with(int key, Spell spell) {
        Spell other = at(1 - key) == spell ? at(key) : at(1 - key);
        return key == 0 ? new QuickSpells(spell, other) : new QuickSpells(other, spell);
    }
}
