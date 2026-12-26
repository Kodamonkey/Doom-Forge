package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.GuardTuning;
import dev.doomforge.combat.core.WeaponProfile;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.Senses;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.stamina.core.StaminaTuning;
import java.util.SplittableRandom;

/**
 * A duel on a flat floor between a simulated player and a {@link Rival}, tick by tick, with the pure rules of the
 * game: those of today or those of the new core. The player always looks at the rival and heals only as Minecraft
 * does with food in the belly. Nobody is pushed by a blow, as in {@code Duel}.
 */
public final class PlayerSim {
    public static final int LONGEST = 20 * 60 * 6;
    static final double REACH = 3;
    static final double TALL = 1.8;
    static final double RIVAL_TALL = 1.95;
    private static final long START = 1000;
    private static final double RUN = 0.28;
    private static final double WALK = 0.216;
    private static final double BACKWARDS = 0.2;
    private static final double GUARDING = 0.3;
    private static final double BODIES = 0.6;
    private static final int HEAL_EVERY = 80;
    private static final int IMMUNE = 10;
    /** Between two attacks of a rival, at least: {@code Strikes}. */
    private static final int PAUSE = 10;
    private static final int BROKEN = 60;

    public final Tally tally = new Tally();
    final Rules rules;
    final Weapon weapon;
    /** Not {@code java.util.Random}: its first numbers for neighbouring seeds are alike. */
    final SplittableRandom random;
    final ComboTuning combos;
    final CriticalTuning criticals;
    final GuardTuning guards = GuardTuning.defaults();
    final StaminaTuning stamina = StaminaTuning.defaults();
    final Rival rival;
    final Mind mind;
    final Hands hands;
    long now = START;
    double x;
    double z;
    /** What the direction keys ask for on this tick, in blocks. */
    double moveX;
    double moveZ;
    double fx;
    double fz;
    final StrikeCycle cycle = new StrikeCycle();
    long staggeredUntil = -1;
    private final float armor;
    private float health = 20;
    private float foe;
    private long hurtAt = -100;
    private float lastHurt;
    private double facingX;
    private double facingZ = -1;
    private long freeAt;
    private int dodging;
    private double dodgeX;
    private double dodgeZ;
    private int side = 1;

    public PlayerSim(Rival rival, Weapon weapon, float armor, Rules rules, long seed) {
        this.rival = rival;
        this.weapon = weapon;
        this.armor = armor;
        this.rules = rules;
        random = new SplittableRandom(seed);
        WeaponProfile profile = WeaponProfile.defaults(weapon.kind());
        combos = profile.apply(ComboTuning.defaults());
        CriticalTuning c = CriticalTuning.defaults();
        criticals = new CriticalTuning(c.streakHits(), c.streakTicks(), profile.apply(c.hit()), c.othersShare(), c.cost(),
                c.staggerTicks(), c.deepDamage(), c.deepStamina());
        mind = rival.mind(() -> (float) random.nextDouble(), now);
        foe = (float) rival.body().health();
        fz = rival.away();
        hands = rules.newCore() ? new NewHands(this) : new TodayHands(this);
    }

    // What came of it.

    public float health() { return health; }

    public float foeHealth() { return foe; }

    public int ticks() { return (int) (now - START); }

    public boolean won() { return foe <= 0 && health > 0; }

    /** Runs to the end. True if the player won. */
    public boolean run(Style style) {
        while (ticks() < LONGEST && health > 0 && foe > 0) tick(style);
        return won();
    }

    // What the player can do.

    double distance() { return Math.hypot(fx - x, fz - z); }

    /** Towards the rival, and to the left of that. */
    void walk(double ahead, double aside) {
        double d = Math.max(1e-6, distance());
        double ux = (fx - x) / d;
        double uz = (fz - z) / d;
        double length = Math.max(1, Math.hypot(ahead, aside));
        boolean runs = ahead > 0.1 && !(rules.slowed() && hands.combo.active());
        double speed = hands.guard.stance() ? WALK * GUARDING : runs ? RUN : ahead < -0.1 ? BACKWARDS : WALK;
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

    private double[] towards(double ahead, double aside) {
        double d = Math.max(1e-6, distance());
        double length = Math.max(1e-6, Math.hypot(ahead, aside));
        return new double[] {((fx - x) / d * ahead + (fz - z) / d * aside) / length,
                ((fz - z) / d * ahead - (fx - x) / d * aside) / length};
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
        moveX = 0;
        moveZ = 0;
        style.act(this);
        hands.tick();
        rival();
        if (now % HEAL_EVERY == 0 && health > 0) health = Math.min(20, health + 1);
    }

    /** @param through a dash goes through bodies; nothing else does */
    void move(double dx, double dz, boolean through) {
        x += dx;
        z += dz;
        double d = distance();
        if (d < BODIES && !through && d > 1e-6) {
            x = fx - (fx - x) / d * BODIES;
            z = fz - (fz - z) / d * BODIES;
        }
    }

    /** The player is where the rival's guard covers. */
    boolean front() {
        double d = Math.max(1e-6, distance());
        return (facingX * (x - fx) + facingZ * (z - fz)) / d >= 0.5 - 1e-9;
    }

    void apply(Answer answer) {
        if (answer.stagger() > 0) {
            stagger(answer.stagger());
        } else if (answer.cuts() && cycle.busy()) {
            end(true);
        }
    }

    void stagger(int ticks) {
        if (ticks <= 0) return;
        if (cycle.busy()) end(true);
        staggeredUntil = Math.max(staggeredUntil, now + ticks);
        if (ticks >= BROKEN) tally.breaks++;
    }

    private void end(boolean cut) {
        cycle.cut();
        freeAt = now + PAUSE;
        mind.ended(cut, now);
    }

    void hurtFoe(float damage) { foe -= damage * share(damage, (float) rival.body().armor()); }

    private static float share(float damage, float armor) {
        return 1 - Math.clamp(armor - damage / 2, armor * 0.2f, 20) / 25;
    }

    private Senses senses() {
        boolean strikes = hands.combo.active();
        return new Senses(distance(), true, front(), strikes ? (int) hands.combo.hitStart() : 0,
                strikes ? hands.combo.hit().impactTick() : 0, REACH + BlowShape.PLAYER_HALF_WIDTH + combos.reachBonus(),
                false, false, false, false, true);
    }

    private void rival() {
        if (staggered() || cycle.busy()) {
            if (!staggered()) advance();
            mind.endure(now, senses(), staggered());
            return;
        }
        face(30);
        Plan plan = mind.think(now, senses());
        double d = Math.max(1e-6, distance());
        if (plan.dodge() != Plan.Dodge.NONE) {
            double ux = (fx - x) / d;
            double uz = (fz - z) / d;
            boolean back = plan.dodge() == Plan.Dodge.BACK;
            dodging = back ? 9 : 5;
            double speed = back ? 0.55 : 0.5;
            side = -side;
            dodgeX = (back ? ux : ux * 0.4 + uz * side * 0.9) * speed;
            dodgeZ = (back ? uz : uz * 0.4 - ux * side * 0.9) * speed;
        }
        if (dodging > 0) {
            dodging--;
            fx += dodgeX;
            fz += dodgeZ;
            return;
        }
        if (plan.attack() != null && now >= freeAt) {
            cycle.begin(rules.newCore() ? new Attack(plan.attack().blows().stream().map(rival::blow).toList())
                    : plan.attack());
            mind.began(plan.attack(), now);
            return;
        }
        double ux = (x - fx) / d;
        double uz = (z - fz) / d;
        double pace = rival.body().speed() / 20;
        double ahead = switch (plan.feet()) {
            case STAND -> 0;
            case CLOSE_IN -> d > 1.2 ? rival.body().rush() / 20 : 0;
            case BACK_OFF -> -pace;
            case CIRCLE -> d < plan.near() ? -pace : d > plan.far() ? pace : 0;
        };
        double around = plan.feet() == Plan.Feet.CIRCLE && ahead == 0 ? pace * 0.6 : 0;
        if (mind.stance() == Stance.GUARD) {
            ahead *= 0.6;
            around *= 0.6;
        }
        fx += ux * ahead + uz * around;
        fz += uz * ahead - ux * around;
    }

    private void face(double most) {
        double wanted = Math.atan2(z - fz, x - fx);
        double current = Math.atan2(facingZ, facingX);
        double turn = Math.IEEEremainder(wanted - current, 2 * Math.PI);
        current += Math.clamp(turn, -Math.toRadians(most), Math.toRadians(most));
        facingX = Math.cos(current);
        facingZ = Math.sin(current);
    }

    private void advance() {
        StrikeCycle.Event event = cycle.tick();
        if (event == StrikeCycle.Event.OVER) {
            end(false);
            return;
        }
        if (!cycle.locked()) face(30);
        Blow blow = cycle.blow();
        if (cycle.stepping()) {
            double step = Math.min(blow.advance() / Blow.STEP_TICKS, Math.max(0, distance() - BODIES));
            fx += facingX * step;
            fz += facingZ * step;
        }
        if (event == StrikeCycle.Event.LANDS) land(blow);
    }

    /** Somewhere, seen from the rival. */
    BlowShape.Spot spot(double atX, double atZ, double height) {
        double dx = atX - fx;
        double dz = atZ - fz;
        return new BlowShape.Spot(dx * facingX + dz * facingZ, dx * facingZ - dz * facingX, 0, height,
                BlowShape.PLAYER_HALF_WIDTH);
    }

    private void land(Blow blow) {
        double height = hands.height();
        boolean caught = blow.shape().catches(spot(x, z, height), RIVAL_TALL);
        if (caught && !hands.protectedNow()) {
            boolean stopped = blow.guardable() && (hands.parries(blow) || hands.guards(blow.damage()));
            if (!stopped) wound(blow);
            return;
        }
        if (!caught && height < TALL && blow.shape().catches(spot(x, z, TALL), RIVAL_TALL)) {
            tally.answer(Tally.Answered.ROLL);
        }
        hands.dodged(blow, now - hands.dashedAt());
    }

    private void wound(Blow blow) {
        boolean shaken = now - hurtAt < IMMUNE;
        if (shaken && blow.damage() <= lastHurt) return;
        float taken = shaken ? blow.damage() - lastHurt : blow.damage();
        lastHurt = blow.damage();
        if (!shaken) hurtAt = now;
        float lost = taken * share(taken, armor);
        health -= lost;
        tally.lost += lost;
        hands.streak.lose();
        tally.hurtBy.merge(blow.id(), 1, Integer::sum);
    }
}
