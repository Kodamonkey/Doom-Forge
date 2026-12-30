package dev.doomforge.candle.core;

/**
 * The three of the candle and their numbers (enemies design, 5).
 *
 * @param damage of its commonest blow; the others are a share of it
 */
public enum Soldier {
    CANDLE("candle", 24, 2, 6, 0.27, 6),
    ARCHER("candle_archer", 20, 0, 4, 0.26, 6),
    SERGEANT("candle_sergeant", 70, 8, 8, 0.27, 20);

    /** What it takes to break the guard of the sergeant. */
    public static final float POSTURE = 80;

    private final String id;
    private final double health;
    private final double armor;
    private final double damage;
    private final double speed;
    private final int experience;

    Soldier(String id, double health, double armor, double damage, double speed, int experience) {
        this.id = id;
        this.health = health;
        this.armor = armor;
        this.damage = damage;
        this.speed = speed;
        this.experience = experience;
    }

    public String id() { return id; }

    public double health() { return health; }

    public double armor() { return armor; }

    public double damage() { return damage; }

    public double speed() { return speed; }

    public int experience() { return experience; }
}
