package dev.doomforge.combat.core.sim;

/** @param flask drinks in it, of eight health each */
public record Gear(Weapon weapon, float armor, float toughness, int flask) {
    /** Iron armour and an iron sword, as whoever meets the first rivals, and the flask of who gets as far as a guardian. */
    public static final Gear IRON = new Gear(Weapon.IRON, 15, 0, 3);

    /** Share of a blow that gets through, as the body of straw counts it. */
    double lets(float damage) { return 1 - Math.clamp(armor - damage / (2 + toughness / 4.0), armor / 5.0, 20) / 25; }

    public Gear with(Weapon other) { return new Gear(other, armor, toughness, flask); }
}
