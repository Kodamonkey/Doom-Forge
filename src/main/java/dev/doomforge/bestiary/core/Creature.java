package dev.doomforge.bestiary.core;

/** The creatures of the fog and the numbers they start from (first version design, section 10). */
public enum Creature {
    CINDERLING("cinderling", 16, 0, 4, 0.345, 5),
    STALKER("stalker", 28, 2, 8, 0.33, 10),
    SLAG_SENTINEL("slag_sentinel", 50, 12, 9, 0.25, 15),
    LANTERN_WRAITH("lantern_wraith", 20, 0, 4, 0.14, 10);

    private final String id;
    private final double health;
    private final double armor;
    private final double damage;
    private final double speed;
    private final int experience;

    Creature(String id, double health, double armor, double damage, double speed, int experience) {
        this.id = id;
        this.health = health;
        this.armor = armor;
        this.damage = damage;
        this.speed = speed;
        this.experience = experience;
    }

    /** Also its section in the config. */
    public String id() { return id; }

    public double health() { return health; }

    public double armor() { return armor; }

    /** Of its blow, in Normal. */
    public double damage() { return damage; }

    /** The attribute; on the ground, blocks per second are about 44 times its square. */
    public double speed() { return speed; }

    public int experience() { return experience; }
}
