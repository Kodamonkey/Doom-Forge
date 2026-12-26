package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.WeaponKind;

/** @param damage of the item, before what each strike makes of it */
public record Weapon(WeaponKind kind, float damage) {
    public static final Weapon STONE = new Weapon(WeaponKind.NORMAL, 5);
    public static final Weapon IRON = new Weapon(WeaponKind.NORMAL, 6);
    public static final Weapon DIAMOND = new Weapon(WeaponKind.NORMAL, 7);
    public static final Weapon DAGGERS = new Weapon(WeaponKind.LIGHT, 5);
    public static final Weapon GREATSWORD = new Weapon(WeaponKind.HEAVY, 9.5f);
}
