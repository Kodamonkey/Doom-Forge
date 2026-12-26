package dev.doomforge.rival.core;

import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.GuardMath;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.GuardTuning;
import dev.doomforge.combat.core.StreakState;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.core.WeaponProfile;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.stamina.core.StaminaState;
import dev.doomforge.stamina.core.StaminaTuning;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Function;

/**
 * A fight on a flat floor between a rival and a simulated player, tick by tick, with the same rules as the game:
 * combo, guard, parry, streak, critical, stamina, dash and the cycle of a blow. The player heals only as Minecraft
 * does with food in the belly and nothing else.
 */
final class Duel {
    /** What a player does with their hands. Asked once a tick. */
    interface Style {
        void act(Duel d);
    }

    record Weapon(WeaponKind kind, float damage) {
        static final Weapon STONE = new Weapon(WeaponKind.NORMAL, 5);
        static final Weapon IRON = new Weapon(WeaponKind.NORMAL, 6);
        static final Weapon DIAMOND = new Weapon(WeaponKind.NORMAL, 7);
        static final Weapon DAGGERS = new Weapon(WeaponKind.LIGHT, 5);
        static final Weapon GREATSWORD = new Weapon(WeaponKind.HEAVY, 9.5f);
    }

    static final int LONGEST = 20 * 60 * 6;
    private static final int DASH_TICKS = 6;
    private static final int DASH_SAFE = 8;
    private static final int DASH_WAIT = 15;
    private static final double DASH_SPEED = 0.8;
    static final double RUN = 0.28;
    static final double WALK = 0.216;
    private static final double BACKWARDS = 0.2;
    private static final int PAUSE = 10;
    private static final int FLASK = 3;
    private static final int DRINK_TICKS = 24;
    private static final float DRINK = 8;
    private static final int HEAL_EVERY = 80;
    private static final Set<ComboFlag> NONE = EnumSet.noneOf(ComboFlag.class);

    /** Where a guardian fights: the pillars of the simulated tower stand around this. */
    private static final Pillars.Place CENTRE = new Pillars.Place(0, 5);
    private static final double TOWER = 11.5;

    /** @param of the spell it comes from */
    private record Bolt(String of, double[] at, double vx, double vz, float damage, int[] left) {}

    /** Not {@code java.util.Random}: its first numbers for neighbouring seeds are alike. */
    final SplittableRandom random;
    final Mind mind;
    final Weapon weapon;
    final ComboTuning combos;
    final CriticalTuning criticals;
    final GuardTuning guards = GuardTuning.defaults();
    final StaminaTuning stamina = StaminaTuning.defaults();
    private final float armor;

    long now = 1000;
    // The player.
    float health = 20;
    double x;
    double z;
    final ComboState combo = new ComboState();
    final GuardState guard = new GuardState();
    final StreakState streak = new StreakState();
    final StaminaState breath = StaminaState.full(stamina);
    private int seq;
    private double moveX;
    private double moveZ;
    private double dashX;
    private double dashZ;
    long dashStart = -100;
    private long safeUntil = -100;
    private long hurtAt = -100;
    /** Without guard until then: Oren waits. */
    private long downUntil = -100;
    private float lastHurt;
    private double flungX;
    private double flungZ;
    // The rival.
    float foe;
    private final float foeArmor;
    private final RivalBody body;
    double fx;
    double fz = 8;
    private double facingX;
    private double facingZ = -1;
    final StrikeCycle cycle = new StrikeCycle();
    long staggeredUntil = -1;
    private long freeAt;
    private int dodging;
    private double dodgeX;
    private double dodgeZ;
    private int side = 1;
    private final List<Bolt> bolts = new ArrayList<>();
    /** Where the shock of the oath began, and when. */
    private double[] shock;
    private long shockAt;
    private Pillars.Place goingTo;
    /** Drinks of the flask that are left, as everybody has who gets this far, and ticks until the one in hand is down. */
    int flask;
    private int drinking;
    int oaths;
    int blinks;
    /** What hurt the player, by blow. */
    final Map<String, Integer> hurtBy = new java.util.TreeMap<>();
    int blocked;
    int landed;
    int breaks;
    /** Blows of the player's that were turned back. */
    int parriedBack;

    Duel(boolean knight, Weapon weapon, float armor, long seed) {
        this(knight, weapon, armor, seed, KnightTuning.defaults(), ArcanistTuning.defaults());
    }

    Duel(boolean knight, Weapon weapon, float armor, long seed, KnightTuning k, ArcanistTuning a) {
        this(knight ? c -> new KnightMind(k, c, 1000) : c -> new ArcanistMind(a, c, 1000), knight ? k.body() : a.body(),
                knight ? 6 : 11, weapon, armor, seed);
    }

    static Duel oren(OrenTuning t, Weapon weapon, float armor, long seed) {
        Duel d = new Duel(c -> new OrenMind(t, c, 1000), t.knight().body(), 6, weapon, armor, seed);
        d.flask = FLASK;
        return d;
    }

    static Duel ysra(YsraTuning t, Weapon weapon, float armor, long seed) {
        Duel d = new Duel(c -> new YsraMind(t, c, 1000), t.arcanist().body(), 9, weapon, armor, seed);
        d.flask = FLASK;
        return d;
    }

    private Duel(Function<Chance, Mind> who, RivalBody body, double away, Weapon weapon, float armor, long seed) {
        random = new SplittableRandom(seed);
        this.weapon = weapon;
        this.armor = armor;
        WeaponProfile profile = WeaponProfile.defaults(weapon.kind);
        combos = profile.apply(ComboTuning.defaults());
        CriticalTuning c = CriticalTuning.defaults();
        criticals = new CriticalTuning(c.streakHits(), c.streakTicks(), profile.apply(c.hit()), c.othersShare(), c.cost(),
                c.staggerTicks(), c.deepDamage(), c.deepStamina());
        mind = who.apply(() -> (float) random.nextDouble());
        this.body = body;
        foe = (float) body.health();
        foeArmor = (float) body.armor();
        fz = away;
    }

    // What the player can do.

    double distance() { return Math.hypot(fx - x, fz - z); }

    /** Towards the rival, and to the left of that. */
    void walk(double ahead, double aside) {
        double d = Math.max(1e-6, distance());
        double ux = (fx - x) / d;
        double uz = (fz - z) / d;
        double length = Math.max(1, Math.hypot(ahead, aside));
        double speed = guard.stance() ? WALK * 0.3 : ahead > 0.1 && !combo.active() ? RUN : ahead < -0.1 ? BACKWARDS : WALK;
        moveX = (ux * ahead + uz * aside) / length * speed;
        moveZ = (uz * ahead - ux * aside) / length * speed;
    }

    boolean dash(double ahead, double aside) {
        if (now - dashStart < DASH_WAIT) return false;
        double d = Math.max(1e-6, distance());
        double length = Math.max(1e-6, Math.hypot(ahead, aside));
        dashX = ((fx - x) / d * ahead + (fz - z) / d * aside) / length * DASH_SPEED;
        dashZ = ((fz - z) / d * ahead - (fx - x) / d * aside) / length * DASH_SPEED;
        dashStart = now;
        safeUntil = now + DASH_SAFE;
        combo.cancel();
        return true;
    }

    /** The attack button, held or pressed: the critical comes by itself when it is deserved. */
    void attack() {
        if (streak.charged(criticals) && breath.covers(criticals.cost())) {
            if (combo.active() && combo.hitIndex() == ComboState.CRITICAL) return;
            combo.requestCritical(criticals.hit(), ++seq);
            if (combo.active()) return;
        }
        if (!guard.stance()) combo.press(now, ++seq, NONE, combos, true);
    }

    void raiseGuard() {
        if (guard.held()) return;
        if (combo.active()) combo.loseWeapon();
        guard.press(now, guards, true);
    }

    boolean drinks() { return drinking > 0; }

    void drink() {
        if (flask > 0 && drinking == 0 && !combo.active() && !guard.held()) drinking = DRINK_TICKS;
    }

    void lowerGuard() { guard.hold(false); }

    // What the player sees.

    Blow blow() { return cycle.blow(); }

    boolean staggered() { return now < staggeredUntil; }

    boolean resting() { return cycle.phase() == StrikePhase.RECOVERY; }

    /** Runs to the end. True if the player won. */
    boolean run(Style style) {
        for (int i = 0; i < LONGEST && health > 0 && foe > 0; i++) {
            tick(style);
        }
        return foe <= 0 && health > 0;
    }

    void tick(Style style) {
        now++;
        moveX = 0;
        moveZ = 0;
        if (drinking > 0) {
            if (--drinking == 0) {
                health = Math.min(20, health + DRINK);
                flask--;
            }
            walk(-0.3, 0);
        } else {
            style.act(this);
        }
        player();
        rival();
        fly();
        shake();
        if (now % HEAL_EVERY == 0 && health > 0) health = Math.min(20, health + 1);
    }

    private void player() {
        for (ComboEvent e : combo.tick(now, NONE, combos, true)) {
            if (e.type() == ComboEvent.Type.STARTED) {
                safeUntil = Math.min(safeUntil, now);
                if (e.critical()) {
                    streak.lose();
                    breath.spend(criticals.cost(), stamina);
                }
            } else if (e.type() == ComboEvent.Type.IMPACT) {
                strike(e.hit());
            }
        }
        guard.update(now, NONE, combo.active(), guards);
        streak.tick(now, criticals);
        breath.tick(!guard.stance(), stamina);
        boolean dashing = now - dashStart < DASH_TICKS;
        double speed = combo.active() ? 0.6 : 1;
        x += dashing ? dashX : moveX * speed + flungX;
        z += dashing ? dashZ : moveZ * speed + flungZ;
        flungX *= 0.85;
        flungZ *= 0.85;
        if (Math.hypot(flungX, flungZ) < 0.05) flungX = flungZ = 0;
        double d = distance();
        if (d < 0.6 && !dashing && d > 1e-6) { // Two bodies do not share a place.
            x = fx - (fx - x) / d * 0.6;
            z = fz - (fz - z) / d * 0.6;
        }
    }

    private boolean front() {
        double d = Math.max(1e-6, distance());
        return (facingX * (x - fx) + facingZ * (z - fz)) / d >= 0.5 - 1e-9;
    }

    private void strike(int index) {
        if (distance() > 3 + combos.reachBonus() + BlowShape.PLAYER_HALF_WIDTH) return;
        boolean critical = index == ComboState.CRITICAL;
        Answer answer = mind.answer(new Hit(critical ? BlowKind.CRITICAL : BlowKind.COMBO, weapon.kind,
                Math.max(0, index), front(), (int) (now - combo.hitStart())), now);
        apply(answer);
        if (answer.result() != BlowResult.LANDS) {
            blocked++;
            boolean parried = answer.result() == BlowResult.PARRIED;
            parriedBack += parried ? 1 : 0;
            combo.interrupt(now, parried ? guards.cutTicks() : guards.bounceTicks());
            if (parried) guard.breakFor(now, guards.cutTicks());
            return;
        }
        if (answer.dodges()) return;
        landed++;
        float share = mind instanceof OrenMind oren ? oren.takes(now) : mind instanceof YsraMind ysra
                ? ysra.takes(cycle.busy() || staggered()) : 1;
        hurtFoe(share * weapon.damage * (critical ? criticals.hit() : combos.hit(index)).damageFraction());
        if (!critical) streak.connect(now, criticals);
    }

    private void apply(Answer answer) {
        if (answer.stagger() > 0) {
            stagger(answer.stagger());
        } else if (answer.cuts() && cycle.busy()) {
            end(true);
        }
    }

    private void stagger(int ticks) {
        if (mind instanceof OrenMind oren) ticks = oren.reels(ticks, now);
        if (ticks <= 0) return;
        if (cycle.busy()) end(true);
        staggeredUntil = Math.max(staggeredUntil, now + ticks);
        if (ticks >= 60) breaks++;
    }

    private void end(boolean cut) {
        cycle.cut();
        freeAt = now + PAUSE;
        mind.ended(cut, now);
    }

    private void hurtFoe(float damage) { foe -= damage * share(damage, foeArmor); }

    private static float share(float damage, float armor) {
        return 1 - Math.clamp(armor - damage / 2, armor * 0.2f, 20) / 25;
    }

    private Senses senses() {
        return new Senses(distance(), true, front(), combo.active() ? (int) combo.hitStart() : 0,
                combo.active() ? combo.hit().impactTick() : 0, 3.3 + combos.reachBonus(),
                drinking > 0, false, false, mind instanceof YsraMind
                        && Math.hypot(fx - CENTRE.x(), fz - CENTRE.z()) > TOWER - 1.4 && further(), true);
    }

    /** Away from the player there is only the edge. */
    private boolean further() {
        double d = Math.max(1e-6, distance());
        return Math.hypot(fx + (fx - x) / d - CENTRE.x(), fz + (fz - z) / d - CENTRE.z()) > TOWER;
    }

    private void rival() {
        float share = foe / (float) body.health();
        if (mind instanceof OrenMind oren) {
            oren.told(share, now < downUntil);
        } else if (mind instanceof YsraMind ysra) {
            ysra.told(share, false, true);
            double out = Math.hypot(fx - CENTRE.x(), fz - CENTRE.z());
            if (out > TOWER) { // She does not walk off her tower.
                fx = CENTRE.x() + (fx - CENTRE.x()) * TOWER / out;
                fz = CENTRE.z() + (fz - CENTRE.z()) * TOWER / out;
            }
        }
        if (staggered() || cycle.busy()) {
            if (!staggered()) advance();
            mind.endure(now, senses(), staggered());
            return;
        }
        face(30);
        boolean fading = mind.stance() == Stance.FADING;
        Plan plan = mind.think(now, senses());
        if (!fading && mind.stance() == Stance.FADING) goingTo = pillar();
        if (fading && mind.stance() != Stance.FADING) arrive((YsraMind) mind);
        if (plan.dodge() != Plan.Dodge.NONE) {
            double d = Math.max(1e-6, distance());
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
            cycle.begin(plan.attack());
            mind.began(plan.attack(), now);
            return;
        }
        double d = Math.max(1e-6, distance());
        double ux = (x - fx) / d;
        double uz = (z - fz) / d;
        double ahead = switch (plan.feet()) {
            case STAND -> 0;
            case CLOSE_IN -> d > 1.2 ? body.rush() / 20 : 0;
            case CHASE -> RivalBody.CHASE / 20;
            case BACK_OFF -> -body.speed() / 20;
            case CIRCLE -> d < plan.near() ? -body.speed() / 20 : d > plan.far() ? body.speed() / 20 : 0;
        };
        double around = plan.feet() == Plan.Feet.CIRCLE && ahead == 0 ? body.speed() / 20 * 0.6 : 0;
        if (mind.stance() == Stance.GUARD) {
            ahead *= 0.6;
            around *= 0.6;
        }
        fx += ux * ahead + uz * around;
        fz += uz * ahead - ux * around;
    }

    private void face(double most) {
        double d = Math.max(1e-6, distance());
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
            double step = Math.min(blow.advance() / Blow.STEP_TICKS, Math.max(0, distance() - 0.6));
            fx += facingX * step;
            fz += facingZ * step;
        }
        if (event == StrikeCycle.Event.LANDS) land(blow);
    }

    private Pillars.Place pillar() {
        List<Pillars.Place> open = Pillars.without(CENTRE);
        return Pillars.next(open, new Pillars.Place(fx, fz), List.of(new Pillars.Place(x, z)),
                ((YsraMind) mind).numbers().blink().clear(), () -> (float) random.nextDouble());
    }

    private void arrive(YsraMind ysra) {
        if (goingTo == null) return;
        if (goingTo.to(new Pillars.Place(x, z)) < ysra.numbers().blink().taken()) {
            stagger(ysra.numbers().blink().lost());
            return;
        }
        fx = goingTo.x();
        fz = goingTo.z();
        blinks++;
        ysra.arrived(now);
    }

    private void cast(String of, double speed, float damage, double turn) {
        double d = Math.max(1e-6, distance());
        double ux = (x - fx) / d;
        double uz = (z - fz) / d;
        double c = Math.cos(Math.toRadians(turn));
        double s = Math.sin(Math.toRadians(turn));
        bolts.add(new Bolt(of, new double[] {fx, fz}, (ux * c - uz * s) * speed, (ux * s + uz * c) * speed, damage, new int[] {40}));
    }

    private void land(Blow blow) {
        switch (blow.id()) {
            case OrenBlows.OATH -> {
                ((OrenMind) mind).swear(now);
                oaths++;
                shock = new double[] {fx, fz};
                shockAt = now;
            }
            case YsraBlows.FAN -> {
                YsraTuning.Fan f = ((YsraMind) mind).numbers().fan();
                for (int i = -1; i <= 1; i++) {
                    cast(blow.id(), ((ArcanistMind) mind).tuning().bolts().speed(), f.damage(), i * f.turn());
                }
            }
            case YsraBlows.DARK -> ((YsraMind) mind).darken();
            case ArcanistBlows.BOLT, ArcanistBlows.CHARGED -> {
                ArcanistTuning t = ((ArcanistMind) mind).tuning();
                cast(blow.id(), t.bolts().speed(), blow.id().equals(ArcanistBlows.BOLT) ? t.bolts().damage() : t.bolts().chargedDamage(), 0);
            }
            case ArcanistBlows.REPULSION -> {
                ArcanistTuning.Repulsion r = ((ArcanistMind) mind).tuning().repulsion();
                if (distance() <= r.radius()) {
                    if (hurt(blow, r.damage(), false)) {
                        double d = Math.max(1e-6, distance());
                        flungX = (x - fx) / d * r.push() * 0.6;
                        flungZ = (z - fz) / d * r.push() * 0.6;
                    }
                }
                ((ArcanistMind) mind).pushed(now);
            }
            default -> {
                double dx = x - fx;
                double dz = z - fz;
                BlowShape.Spot spot = new BlowShape.Spot(dx * facingX + dz * facingZ, dx * facingZ - dz * facingX, 0, 1.8, 0.3);
                if (blow.shape().catches(spot, 1.95)) hurt(blow, blow.damage(), true);
            }
        }
    }

    /** The shock of the oath runs along the floor; nobody jumps here, so it has to be left behind or dashed through. */
    private void shake() {
        if (shock == null) return;
        OrenTuning t = ((OrenMind) mind).numbers();
        WaveRing ring = new WaveRing(t.oath().reach(), t.oath().speed());
        int tick = (int) (now - shockAt) + 1;
        if (ring.over(tick)) {
            shock = null;
        } else if (ring.touches(tick, Math.hypot(x - shock[0], z - shock[1]), 0.3, 0) && now > safeUntil) {
            hurt(OrenBlows.shock(t), t.oath().damage(), false);
            shock = null;
        }
    }

    private void fly() {
        for (Iterator<Bolt> it = bolts.iterator(); it.hasNext();) {
            Bolt b = it.next();
            double sx = b.at[0];
            double sz = b.at[1];
            double t = Math.clamp(((x - sx) * b.vx + (z - sz) * b.vz) / (b.vx * b.vx + b.vz * b.vz), 0, 1);
            if (Math.hypot(x - sx - b.vx * t, z - sz - b.vz * t) < 0.6 && now > safeUntil) {
                hurt(b.of, null, b.damage, false);
                it.remove();
                continue;
            }
            b.at[0] += b.vx;
            b.at[1] += b.vz;
            if (--b.left[0] <= 0) it.remove();
        }
    }

    private boolean hurt(Blow blow, float damage, boolean byHand) { return hurt(blow.id(), blow, damage, byHand); }

    /** True if it hurt. */
    private boolean hurt(String what, Blow blow, float damage, boolean byHand) {
        if (now <= safeUntil) return false;
        boolean steel = byHand && blow.guardable();
        if (steel && guard.parries(now, guards.parryTicks())) {
            guard.markParried();
            streak.charge(now, criticals);
            stagger(guards.staggerTicks());
            int longer = mind.parried(now);
            if (longer > 0) stagger(longer);
            return false;
        }
        guard.update(now, NONE, combo.active(), guards);
        if (steel && guard.up(now, guards)) {
            float times = mind instanceof OrenMind oren && oren.sworn(now) ? oren.numbers().oath().guardTimes() : 1;
            if (!breath.spend(GuardMath.cost(damage, 0, guards) * times, stamina)) {
                guard.breakFor(now, guards.breakTicks());
                downUntil = now + guards.breakTicks();
            }
            return false;
        }
        boolean shaken = now - hurtAt < 10;
        if (shaken && damage <= lastHurt) return false;
        float taken = shaken ? damage - lastHurt : damage;
        lastHurt = damage;
        if (!shaken) hurtAt = now;
        health -= taken * share(taken, armor);
        drinking = 0;
        double d_ = distance();
        streak.lose();
        hurtBy.merge(what + (d_ > 5 ? " far" : ""), 1, Integer::sum);
        return true;
    }

    int bolts() { return bolts.size(); }

    /** One of its bolts is this many ticks away, or less. */
    boolean boltComesWithin(int ticks) {
        for (Bolt b : bolts) {
            boolean towards = (x - b.at[0]) * b.vx + (z - b.at[1]) * b.vz > 0;
            if (towards && Math.hypot(x - b.at[0], z - b.at[1]) <= Math.hypot(b.vx, b.vz) * ticks + 0.6) return true;
        }
        return false;
    }
}
