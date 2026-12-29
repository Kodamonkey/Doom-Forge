package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.GuardTuning;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.WeaponProfile;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.stamina.core.StaminaTuning;
import java.util.random.RandomGenerator;

/**
 * A duel on a flat floor between a simulated player and a {@link Rival}, tick by tick, with the pure rules of the
 * game: those of today or those of the new core. The player always looks at the rival and heals only as Minecraft
 * does with food in the belly.
 */
public final class PlayerSim {
    public static final int LONGEST = 20 * 60 * 6;
    static final double REACH = 3;
    static final double TALL = 1.8;
    private static final long START = 1000;
    private static final double RUN = 0.28;
    private static final double WALK = 0.216;
    private static final double BACKWARDS = 0.2;
    private static final double GUARDING = 0.3;
    /** How much two bodies in the same place come apart on a tick. */
    private static final double APART = 0.2;
    private static final int HEAL_EVERY = 80;
    private static final int IMMUNE = 10;
    private static final int DRINK_TICKS = 24;
    private static final float DRINK = 8;
    /** What a blow of a creature pushes. */
    private static final double PUSH = 0.4;

    public final Tally tally = new Tally();
    final Rules rules;
    final Weapon weapon;
    final long seed;
    final RandomGenerator random;
    final ComboTuning combos;
    final CriticalTuning criticals;
    final GuardTuning guards;
    final StaminaTuning stamina = StaminaTuning.defaults();
    final Hands hands;
    final Bolts bolts = new Bolts(this);
    long now = START;
    double x;
    double z;
    /** What the direction keys ask for on this tick, in blocks. */
    double moveX;
    double moveZ;
    /** Where the rival stands, and what it is doing. */
    double fx;
    double fz;
    final StrikeCycle cycle = new StrikeCycle();
    long staggeredUntil = -1;
    final Foe foe;
    /** What a blow has made of the player's body. */
    final Shove shoved = new Shove();
    /** What a push does to it with {@link Rules#DUEL}, that knows of no {@link Shove}. */
    private double flungX;
    private double flungZ;
    private final Gear gear;
    /** Drinks that are left, and ticks until the one in hand is down. */
    int flask;
    private int drinking;
    private final int longest;
    private double health = 20;
    private long hurtAt = -100;
    private float lastHurt;
    /** Most degrees that the look turns on a tick; {@link #turnsUpTo}. */
    private double turn = Double.POSITIVE_INFINITY;
    private double lookX;
    private double lookZ = 1;

    /** With nothing to drink. */
    public PlayerSim(Rival rival, Weapon weapon, float armor, Rules rules, long seed) {
        this(rival, new Gear(weapon, armor, 0, 0), rules, seed);
    }

    public PlayerSim(Rival rival, Gear gear, Rules rules, long seed) {
        this.gear = gear;
        this.rules = rules;
        weapon = gear.weapon();
        flask = gear.flask();
        guards = rules.newCore() ? GuardTuning.defaults().withNewCore() : GuardTuning.defaults();
        this.seed = seed;
        longest = rival.longest();
        random = rival.dice(seed);
        WeaponProfile profile = WeaponProfile.defaults(weapon.kind());
        combos = profile.apply(ComboTuning.defaults());
        CriticalTuning c = CriticalTuning.defaults();
        criticals = new CriticalTuning(c.streakHits(), c.streakTicks(), profile.apply(c.hit()), c.othersShare(), c.cost(),
                c.staggerTicks(), c.deepDamage(), c.deepStamina());
        fz = rival.away();
        foe = rival.enter(this);
        hands = rules.straw() ? new StrawHands(this, rival.strawCritical()) : rules.newCore() ? new NewHands(this) : new TodayHands(this);
    }

    float luck() { return (float) random.nextDouble(); }

    // What came of it.

    public double health() { return health; }

    public double foeHealth() { return foe.health(); }

    public int ticks() { return (int) (now - START); }

    public boolean won() { return foe.health() <= 0 && health > 0; }

    /** Runs to the end. True if the player won. */
    public boolean run(Style style) {
        while (ticks() < longest && health > 0 && foe.health() > 0) tick(style);
        return won();
    }

    // What the player can do.

    /** From now on the look follows the rival no quicker than this, and the keys go by the look. */
    void turnsUpTo(double degrees) { turn = degrees; }

    private void look() {
        double d = distance();
        if (d < 1e-6) return;
        double wanted = Math.atan2(fz - z, fx - x);
        double current = Math.atan2(lookZ, lookX);
        double most = Math.toRadians(Math.min(turn, 180));
        current += Math.clamp(Math.IEEEremainder(wanted - current, 2 * Math.PI), -most, most);
        lookX = Math.cos(current);
        lookZ = Math.sin(current);
    }

    /** The rival is inside an arc so wide in front of the player. */
    boolean faces(double degrees) {
        if (turn >= 180) return true;
        double d = Math.max(1e-6, distance());
        return (lookX * (fx - x) + lookZ * (fz - z)) / d >= Math.cos(Math.toRadians(degrees / 2)) - 1e-9;
    }

    private double aheadX() { return turn >= 180 ? (fx - x) / Math.max(1e-6, distance()) : lookX; }

    private double aheadZ() { return turn >= 180 ? (fz - z) / Math.max(1e-6, distance()) : lookZ; }

    double distance() { return Math.hypot(fx - x, fz - z); }

    /** With the back to it, which is how one runs away. Nothing can be done to the rival meanwhile. */
    void flee() {
        double d = Math.max(1e-6, distance());
        moveX = (x - fx) / d * RUN * rules.pace();
        moveZ = (z - fz) / d * RUN * rules.pace();
    }

    /** To a place, turning round if need be. */
    void run(double toX, double toZ) {
        double dx = toX - x;
        double dz = toZ - z;
        double far = Math.hypot(dx, dz);
        double speed = Math.min(far, (hands.guard.stance() ? WALK * GUARDING : RUN) * rules.pace());
        moveX = far < 0.05 ? 0 : dx / far * speed;
        moveZ = far < 0.05 ? 0 : dz / far * speed;
    }

    /** Towards the rival, and to the left of that. */
    void walk(double ahead, double aside) {
        double ux = aheadX();
        double uz = aheadZ();
        double length = Math.max(1, Math.hypot(ahead, aside));
        boolean runs = ahead > 0.1 && !(rules.slowed() && hands.striking());
        double speed = hands.guard.stance() ? WALK * GUARDING : runs ? RUN : ahead < -0.1 ? BACKWARDS : WALK;
        speed *= rules.pace();
        moveX = (ux * ahead + uz * aside) / length * speed;
        moveZ = (uz * ahead - ux * aside) / length * speed;
    }

    boolean dash(double ahead, double aside) {
        double[] u = towards(ahead, aside);
        return hands.dash(u[0], u[1]);
    }

    /** False with the rules of today: nobody rolls. */
    boolean roll(double ahead, double aside) {
        double[] u = towards(ahead, aside);
        return hands.roll(u[0], u[1]);
    }

    boolean drinks() { return drinking > 0; }

    /** From its flask, if it has the hands for it. Until it is down it does nothing else, and a blow takes it away. */
    void drink() {
        if (flask > 0 && drinking == 0 && !hands.striking() && !hands.guardHeld()) drinking = DRINK_TICKS;
    }

    /** One more tick of it. */
    void sip() {
        if (--drinking > 0) return;
        double full = Math.min(20, health + DRINK);
        health = rules.straw() ? full : (float) full;
        flask--;
    }

    void putDown() { drinking = 0; }

    private double[] towards(double ahead, double aside) {
        double length = Math.max(1e-6, Math.hypot(ahead, aside));
        return new double[] {(aheadX() * ahead + aheadZ() * aside) / length, (aheadZ() * ahead - aheadX() * aside) / length};
    }

    // What the player sees.

    Blow blow() { return cycle.blow(); }

    boolean warned() { return cycle.phase() == StrikePhase.WINDUP; }

    boolean staggered() { return now < staggeredUntil; }

    /** A click now leads to a critical. */
    boolean criticalReady() { return hands.criticalReady() && hands.breath.covers(criticals.cost()); }

    boolean resting() { return cycle.phase() == StrikePhase.RECOVERY; }

    // The fight.

    void tick(Style style) {
        now++;
        if (rules.straw()) {
            foe.tick();
            style.act(this);
            return;
        }
        moveX = 0;
        moveZ = 0;
        look();
        if (drinking > 0) {
            sip();
            walk(-0.3, 0);
        } else {
            style.act(this);
        }
        hands.tick();
        settle();
        bolts.tick();
        foe.tick();
        hands.strikes();
        if (now % HEAL_EVERY == 0 && health > 0) health = Math.min(20, (float) (health + 1));
    }

    /** On their own feet, or as far as those reach after a blow. */
    void walkOn(double dx, double dz) {
        if (!shoved.moving()) {
            move(dx + flungX, dz + flungZ, false);
            return;
        }
        shoved.steer(dx, dz);
        Dir step = shoved.tick();
        move(step.x(), step.z(), false);
    }

    /** Thrown away from the rival by more than a blow. */
    void fling(double strength) {
        double d = Math.max(1e-6, distance());
        double ux = (x - fx) / d;
        double uz = (z - fz) / d;
        if (rules.bodies()) {
            shoved.by(strength, ux, uz);
        } else {
            flungX = ux * strength * 0.6;
            flungZ = uz * strength * 0.6;
        }
    }

    private void settle() {
        flungX *= 0.85;
        flungZ *= 0.85;
        if (Math.hypot(flungX, flungZ) < 0.05) flungX = flungZ = 0;
    }

    /** @param through a dash is not even slowed by a body in its way */
    void move(double dx, double dz, boolean through) {
        foe.carry(dx, dz);
        double d = distance();
        double near = foe.touches();
        if (d >= near || through || d < 1e-6) return;
        double ux = (fx - x) / d;
        double uz = (fz - z) / d;
        if (rules.bodies()) { // Minecraft lets one body into another, and pushes both out little by little.
            double apart = Math.min(APART, near - d) / 2;
            x -= ux * apart;
            z -= uz * apart;
            if (!foe.pushable()) return;
            fx += ux * apart;
            fz += uz * apart;
        } else {
            x = fx - ux * near;
            z = fz - uz * near;
        }
    }

    /** Something of the player's, as it reaches the rival. */
    Hit hit(BlowKind kind, int index, int age, Toll toll) {
        return new Hit(kind, weapon.kind(), index, foe.front(), age, toll);
    }

    static float share(float damage, float armor, float toughness) {
        return 1 - Math.clamp(armor - damage / (2 + toughness / 4), armor * 0.2f, 20) / 25;
    }

    /** Somewhere, seen from whoever strikes looking that way. */
    BlowShape.Spot spot(double atX, double atZ, double up, double height) {
        double dx = atX - fx;
        double dz = atZ - fz;
        return new BlowShape.Spot(dx * foe.facingX + dz * foe.facingZ, dx * foe.facingZ - dz * foe.facingX, up, height,
                BlowShape.PLAYER_HALF_WIDTH);
    }

    /** One of the rival's blows is made, and reaches the player or not. True if it hurt. */
    boolean land(Blow blow) { return land(blow, foe.reaches(blow, hands.up(), hands.height())); }

    boolean land(Blow blow, boolean caught) {
        if (hands.blades.untouchable()) return false;
        if (caught) return harm(blow, true);
        if (hands.height() < TALL && foe.reaches(blow, hands.up(), TALL)) tally.answer(Tally.Answered.ROLL);
        hands.dodged(blow, now - hands.dashedAt());
        return false;
    }

    /** A bolt, a wave or a fire touches the player. True if it hurt. */
    boolean harm(Blow blow) { return !hands.blades.untouchable() && harm(blow, false); }

    private boolean harm(Blow blow, boolean byHand) {
        Defense how = hands.defence(blow, faces(guards.coneDegrees()));
        switch (how) {
            case PARRY -> hands.parried(blow);
            case GUARD -> hands.blocked(blow.damage());
            case DASH -> {
                hands.blades.defended();
                if (byHand) hands.dodged(blow, now - hands.dashedAt());
            }
            default -> {
                return wound(blow);
            }
        }
        return false;
    }

    private boolean wound(Blow blow) {
        boolean shaken = now - hurtAt < IMMUNE;
        if (blow.damage() <= 0 || shaken && (rules.straw() || blow.damage() <= lastHurt)) return false;
        float taken = shaken ? blow.damage() - lastHurt : blow.damage();
        lastHurt = blow.damage();
        if (!shaken) hurtAt = now;
        double before = health;
        health = rules.straw() ? health - taken * gear.lets(taken) : (float) (health - taken * share(taken, gear.armor(), gear.toughness()));
        drinking = 0;
        tally.lost += before - health;
        hands.hurt();
        tally.hurtBy.merge(blow.id(), 1, Integer::sum);
        double d = distance();
        if (rules.bodies() && !shaken && d > 1e-6) shoved.by(PUSH, (x - fx) / d, (z - fz) / d);
        return true;
    }
}
