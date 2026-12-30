package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.DefenseAward;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.deep.core.ChannelClock;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.MarkShape;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.deep.core.VhalMind;
import dev.doomforge.deep.core.VhalPhase;
import dev.doomforge.deep.core.VhalPosture;
import dev.doomforge.deep.core.VhalStages;
import dev.doomforge.deep.core.VhalTuning;
import dev.doomforge.deep.core.VhalWounds;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** The last smith: his three phases, his posture and what he leaves on the floor, as {@code Vhal} of the game. */
final class VhalFoe extends Foe {
    private static final double HALF = 0.8;
    private static final double TURN = 30;
    private static final double STEPS_UP_TO = 1.05;
    private static final int PAUSE = 10;
    private static final double ANVIL_X = -4.7;
    /** The edge of the floor, for him and for the player. */
    private static final double EDGE = 20.8;
    static final double RIM = 21;
    /** What somebody who slides over iron keeps of their speed each tick. */
    private static final double SLIDE = 0.546;
    /** Resting for less than this, he does not open the furnace of his chest. */
    private static final int BREATHES = 14;

    /** A piece of floor that burns. */
    static final class Mark {
        final Blow first;
        final Blow then;
        final MarkShape shape;
        final double x;
        final double z;
        final double aheadX;
        final double aheadZ;
        final int warn;
        final int burn;
        int age;

        private Mark(Blow first, Blow then, MarkShape shape, double x, double z, double aheadX, double aheadZ, int warn, int burn) {
            this.first = first;
            this.then = then;
            this.shape = shape;
            this.x = x;
            this.z = z;
            this.aheadX = aheadX;
            this.aheadZ = aheadZ;
            this.warn = warn;
            this.burn = burn;
        }

        boolean covers(double atX, double atZ, double up) {
            double dx = atX - x;
            double dz = atZ - z;
            return shape.covers(dx * aheadX + dz * aheadZ, dx * aheadZ - dz * aheadX, up);
        }
    }

    private final VhalTuning tuning;
    private final double toughness;
    private final VhalBlows blows;
    private final VhalMind mind;
    final VhalStages stages = new VhalStages();
    private final VhalPosture posture;
    final ChannelClock channels = new ChannelClock();
    final List<Mark> marks = new ArrayList<>();
    private double yaw;
    /** What is left of him, from 0 to 1. */
    private double left = 1;
    private boolean charging;
    private boolean struck;
    private long lastImpactAt;
    private long freeAt;
    private long brokenUntil;
    /** Blows that nothing stops and that landed as the floor burst. */
    int overlaps;
    WaveRing wave;
    double waveX;
    double waveZ;
    int waveTick;
    boolean waveSpent;
    /** The cut that his shadow is about to repeat. */
    Blow echo;
    long echoAt;
    double echoX;
    double echoZ;
    private double echoYaw;
    /** What is left of his step back from his shadow. */
    private double backX;
    private double backZ;
    /** It is his shadow who strikes. */
    private boolean shadow;
    /** Posture that a critical takes from him once it has hurt. */
    private float owed;

    VhalFoe(PlayerSim p, VhalTuning tuning, double toughness, VhalBlows blows, VhalMind mind) {
        super(p);
        this.tuning = tuning;
        this.toughness = toughness;
        this.blows = blows;
        this.mind = mind;
        posture = new VhalPosture(tuning.posture());
        p.fx = ANVIL_X;
        p.fz = 0;
        p.x = 0;
        p.z = 10;
        turnTo(0);
        stages.wake();
    }

    // His half of a tick.

    @Override
    void tick() {
        act();
        leaves();
    }

    private void act() {
        VhalStages.Event event = stages.tick(left);
        if (event == VhalStages.Event.CHANGE) {
            p.cycle.cut();
            marks.clear();
            wave = null;
            echo = null;
            p.staggeredUntil = 0;
            channels.cool();
            posture.fill();
            p.fx = ANVIL_X;
            p.fz = 0;
        } else if (event == VhalStages.Event.CHANGED && stages.phase() == VhalPhase.LIT_FORGE) {
            channels.light();
        }
        if (event == VhalStages.Event.FIGHT || event == VhalStages.Event.CHANGED) mind.onAttackOver(stages.phase(), false);
        if (stages.stage() != VhalStages.Stage.FIGHTING) return;
        posture.tick();
        heat();
        p.fx += backX;
        p.fz += backZ;
        backX *= SLIDE;
        backZ *= SLIDE;
        if (p.staggered()) {
            staysOnFloor();
            return;
        }
        if (p.cycle.busy()) advance(); else decide();
        if (staysOnFloor() && charging) p.cycle.endActive();
    }

    private void heat() {
        long pending = p.cycle.busy() ? lastImpactAt - p.now : 0;
        for (Mark m : marks) pending = Math.max(pending, m.warn - m.age);
        boolean changed = channels.tick(pending <= ChannelClock.WARN - VhalMind.FIRE_CLEARANCE, p.random);
        if (changed && channels.stage() == ChannelClock.Stage.BURN && p.cycle.busy() && !p.resting() && !p.cycle.blow().guardable()
                && Math.abs(p.cycle.blow().windup() - p.cycle.elapsed()) < VhalMind.FIRE_CLEARANCE - 2) {
            overlaps++;
        }
    }

    private boolean staysOnFloor() {
        double r = Math.hypot(p.fx, p.fz);
        if (r <= EDGE) return false;
        p.fx *= EDGE / r;
        p.fz *= EDGE / r;
        return true;
    }

    private void decide() {
        VhalMind.Order order = mind.think(stages.phase(), new VhalMind.Sight(p.distance(), p.hands.striking(), p.drinks(), true,
                p.now >= freeAt, channels.untilFire(), stages.judgementDue(left), false));
        double speed = stages.phase() == VhalPhase.LAST_BLADE ? 0.27 : 0.21;
        speed *= p.rules.pace();
        double d = Math.max(0.01, p.distance());
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        turnTo(Math.atan2(ux, uz));
        if (order.attack() != null) {
            if (order.move() == VhalMind.Move.JUDGEMENT) stages.judge();
            p.cycle.begin(order.attack());
            lastImpactAt = p.now + order.attack().lastImpact();
            struck = false;
        } else if (order.walk() == VhalMind.Walk.CLOSE_IN && d > 1.5) {
            p.fx += ux * speed;
            p.fz += uz * speed;
        } else if (order.walk() == VhalMind.Walk.BACK) {
            p.fx -= ux * speed * 0.6;
            p.fz -= uz * speed * 0.6;
        } else if (order.walk() == VhalMind.Walk.CIRCLE) {
            p.fx += uz * speed * 0.6 * mind.way();
            p.fz -= ux * speed * 0.6 * mind.way();
        }
    }

    private void turnTo(double to) {
        yaw = to;
        facingX = Math.sin(to);
        facingZ = Math.cos(to);
    }

    private void advance() {
        StrikeCycle.Event event = p.cycle.tick();
        if (event == StrikeCycle.Event.OVER) {
            over(false);
            return;
        }
        if (event == StrikeCycle.Event.NEXT) struck = false;
        Blow blow = p.cycle.blow();
        if (!p.cycle.locked()) {
            double off = Math.IEEEremainder(Math.atan2(p.x - p.fx, p.z - p.fz) - yaw, 2 * Math.PI);
            turnTo(yaw + Math.clamp(off, -Math.toRadians(TURN), Math.toRadians(TURN)));
        }
        if (p.cycle.stepping()) go(Math.min(p.rules.pace() * blow.advance() / Blow.STEP_TICKS, Math.max(0, p.distance() - STEPS_UP_TO)));
        charging = blow.lunge().charges();
        boolean active = event == StrikeCycle.Event.LANDS || event == StrikeCycle.Event.HITTING;
        if (active && charging) go(blow.lunge().speed());
        if (active && !struck) {
            struck = reaches(blow, p.hands.up(), p.hands.height());
            p.land(blow, struck);
            if (!p.cycle.busy()) {
                leaveEcho(blow); // Turned back before it touched the floor; but his shadow repeats a parried cut too.
                return;
            }
        }
        if (event == StrikeCycle.Event.LANDS) impact(blow);
    }

    private void go(double blocks) {
        p.fx += facingX * blocks;
        p.fz += facingZ * blocks;
    }

    private void impact(Blow blow) {
        double x = p.fx + facingX * VhalBlows.HAMMER_REACH;
        double z = p.fz + facingZ * VhalBlows.HAMMER_REACH;
        boolean lit = stages.phase() == VhalPhase.LIT_FORGE;
        if (blow.id().equals(VhalBlows.ANVIL)) {
            wave = new WaveRing(VhalBlows.WAVE_REACH, VhalBlows.WAVE_SPEED);
            waveX = x;
            waveZ = z;
            waveTick = 0;
            waveSpent = false;
            if (lit) line(x, z);
        } else if (blow.id().equals(VhalBlows.SWEEP_BACK) && lit) {
            line(p.fx, p.fz);
        } else if (blow.id().equals(VhalBlows.SLAG)) {
            for (int i = 0; i < VhalBlows.SLAG_BALLS; i++) {
                marks.add(new Mark(fire("slag", blows.slagDamage()), fire("slag", blows.fireDamage()), MarkShape.disc(VhalBlows.SLAG_RADIUS),
                        p.x + (i == 0 ? 0 : p.random.nextGaussian() * 2), p.z + (i == 0 ? 0 : p.random.nextGaussian() * 2), 0, 1,
                        VhalBlows.SLAG_FALL + i * VhalBlows.SLAG_APART, VhalBlows.EMBERS_TICKS));
            }
        }
        leaveEcho(blow);
    }

    private void line(double x, double z) {
        Blow fire = fire("fire", blows.fireDamage());
        marks.add(new Mark(fire, fire, MarkShape.strip(VhalBlows.FIRE_LENGTH, VhalBlows.FIRE_WIDTH), x, z, facingX, facingZ,
                VhalBlows.FIRE_WARN, VhalBlows.FIRE_TICKS));
    }

    /** What burns on the floor is neither guarded nor parried. */
    private static Blow fire(String id, float damage) {
        return Blow.of(id, 1, 0, 1).shape(BlowShape.none()).power(BlowPower.UNSTOPPABLE).damage(damage);
    }

    private void leaveEcho(Blow blow) {
        if (!VhalBlows.leavesEcho(stages.phase(), blow, p.cycle.index()) || broken()) return;
        echo = blow;
        echoAt = p.now + VhalBlows.ECHO_TICKS;
        echoX = p.fx;
        echoZ = p.fz;
        echoYaw = yaw;
        backX = -facingX * VhalBlows.ECHO_BACK * (1 - SLIDE);
        backZ = -facingZ * VhalBlows.ECHO_BACK * (1 - SLIDE);
    }

    private void over(boolean cut) {
        p.cycle.cut();
        charging = false;
        freeAt = p.now + PAUSE;
        mind.onAttackOver(stages.phase(), cut);
    }

    private void leaves() {
        if (wave != null) {
            waveTick++;
            if (wave.over(waveTick)) {
                wave = null;
            } else if (!waveSpent && wave.touches(waveTick, Math.hypot(p.x - waveX, p.z - waveZ), BlowShape.PLAYER_HALF_WIDTH,
                    p.hands.up())) {
                waveSpent = true;
                p.harm(blows.wave());
            }
        }
        if (echo != null && p.now == echoAt) repeat();
        for (Iterator<Mark> it = marks.iterator(); it.hasNext();) {
            Mark m = it.next();
            m.age++;
            if (m.age > m.warn + m.burn) {
                it.remove();
            } else if (m.age >= m.warn && m.covers(p.x, p.z, p.hands.up()) && (m.age - m.warn) % 10 == 0) {
                p.harm(m.age == m.warn ? m.first : m.then);
            }
        }
        if (channels.stage() == ChannelClock.Stage.BURN && (p.ticks() - 1) % 10 == 0 && p.hands.up() < MarkShape.HEIGHT
                && HallPlan.third(p.x, p.z) == channels.third()) {
            p.harm(fire("channels", blows.fireDamage()));
        }
    }

    /** His shadow makes the same cut again, from where he made it. */
    private void repeat() {
        Blow last = echo;
        echo = null;
        double sin = Math.sin(echoYaw);
        double cos = Math.cos(echoYaw);
        double dx = p.x - echoX;
        double dz = p.z - echoZ;
        BlowShape.Spot at = new BlowShape.Spot(dx * sin + dz * cos, dx * cos - dz * sin, p.hands.up(), p.hands.height(),
                BlowShape.PLAYER_HALF_WIDTH);
        if (!last.shape().catches(at, tall())) return;
        Blow cut = blows.echo(last);
        shadow = true;
        p.harm(new Blow("echo", cut.windup(), cut.active(), cut.recovery(), cut.lock(), cut.shape(), cut.advance(), cut.lunge(),
                cut.power(), cut.guardable(), cut.parryable(), cut.sweeping(), cut.damage(), cut.factor()));
        shadow = false;
    }

    // What there is to see.

    @Override
    boolean lumbers() { return true; }

    @Override
    boolean away() { return stages.stage() != VhalStages.Stage.FIGHTING; }

    @Override
    boolean open() { return p.staggered() && p.staggeredUntil - p.now > 3 || p.resting() && gapes(); }

    @Override
    boolean guards() { return mind.guarding(); }

    /** The step only takes him past the player. */
    @Override
    boolean harms(Blow blow) { return !blow.id().equals(VhalBlows.STEP) && !blow.id().equals(VhalBlows.SLAG); }

    @Override
    Ring ring() {
        return wave == null || waveSpent ? null : new Ring(p.now - waveTick, waveX, waveZ, wave.radius(waveTick), wave.speed());
    }

    @Override
    Shade shade() { return echo == null ? null : new Shade(echoAt, echoX, echoZ, echo.shape().reach()); }

    @Override
    boolean hot(double x, double z, int after) {
        if (runs(x, z)) return true;
        for (Mark m : marks) {
            if (m.age >= Math.min(after, m.warn - 4) && m.covers(x, z, 0)) return true;
        }
        return false;
    }

    // What is done to him.

    @Override
    boolean reaches(Blow blow, double up, double height) {
        if (blow.shape().kind() == BlowShape.Kind.CONTACT) {
            return Math.max(Math.abs(p.x - p.fx), Math.abs(p.z - p.fz)) < HALF + BlowShape.PLAYER_HALF_WIDTH + blow.shape().reach();
        }
        return super.reaches(blow, up, height);
    }

    /** The share of him that is left. */
    double left() { return left; }

    @Override
    double health() { return left * tuning.health(); }

    @Override
    Answer answer(Hit hit) {
        if (!stages.hurtable()) return p.rules.straw() ? Answer.DODGED : Answer.BLOCKED;
        boolean guarded = mind.guarding() && hit.front();
        float cost = hit.toll() == null ? VhalPosture.cost(hit.kind(), hit.weapon(), hit.index(), guarded)
                : guarded ? hit.toll().covered() : hit.toll().bare();
        boolean through = !guarded || hit.kind() == BlowKind.CRITICAL || hit.kind() == BlowKind.CONVERGENCE;
        if (p.rules.straw()) { // Where the critical hurts first, and he stops what breaks him.
            if (through) {
                owed = cost;
            } else {
                mind.onGuarded();
                if (posture.take(cost)) breaks();
            }
            return through ? Answer.LANDS : Answer.BLOCKED;
        }
        if (posture.take(cost)) {
            breaks();
            return Answer.LANDS;
        }
        if (through) return Answer.LANDS;
        mind.onGuarded();
        return Answer.BLOCKED;
    }

    @Override
    void hurt(double damage, BlowKind kind) {
        wound(damage, kind.thrown() ? VhalWounds.Means.BOLT : VhalWounds.Means.HAND, p.distance());
        if (owed > 0 && posture.take(owed)) breaks();
        owed = 0;
    }

    /** @param from how far it comes from */
    void wound(double damage, VhalWounds.Means means, double from) {
        double armor = Math.clamp(tuning.armor() - damage / 2, tuning.armor() / 5, 20);
        float share = VhalWounds.share(tuning, gapes(), p.staggered(), means, from);
        double taken = Math.min(tuning.mostPerHit(), damage * (1 - armor / 25) * share);
        left = Math.max(stages.floor(), left - taken / toughness / tuning.health());
    }

    /** The furnace in his chest stands open. */
    boolean gapes() { return p.staggered() || p.resting() && p.cycle.blow().recovery() >= BREATHES; }

    private void breaks() {
        if (p.cycle.busy()) over(true);
        p.tally.breaks++;
        p.staggeredUntil = brokenUntil = p.now + VhalPosture.BROKEN_TICKS;
    }

    @Override
    void parried(Blow blow, Parry how) {
        if (posture.parried(how)) {
            breaks();
        } else if (!shadow) { // A parried shadow wears him down, and no more.
            if (p.cycle.busy()) over(true);
            p.staggeredUntil = p.now + Math.max(p.guards.staggerTicks(), blow.recovery());
        }
    }

    /** It takes his posture, but by itself it does not stop him. */
    @Override
    void stepped(DefenseAward award) {
        if (posture.take(award.posture())) breaks();
    }

    @Override
    boolean broken() { return p.now < brokenUntil; }

    @Override
    boolean front() {
        BlowShape.Spot at = p.spot(p.x, p.z, 0, 0);
        return p.rules.straw() || at.ahead() >= 0.5 * p.distance();
    }

    @Override
    double half() { return HALF; }

    @Override
    double tall() { return 3.1; }

    @Override
    boolean pushable() { return false; }

    @Override
    boolean holds(double x, double z) { return Math.hypot(x, z) <= RIM; }

    /** Along the rim, for whoever goes against it. */
    @Override
    void carry(double dx, double dz) {
        p.x += dx;
        p.z += dz;
        double r = Math.hypot(p.x, p.z);
        if (r > RIM) {
            p.x *= RIM / r;
            p.z *= RIM / r;
        }
    }

    /** Whether the floor there burns or is about to. */
    boolean burns(double x, double z) {
        if (runs(x, z)) return true;
        for (Mark m : marks) {
            if (m.covers(x, z, 0)) return true;
        }
        return false;
    }

    /** The metal runs there, or warns that it will. */
    boolean runs(double x, double z) {
        return (channels.stage() == ChannelClock.Stage.WARN || channels.stage() == ChannelClock.Stage.BURN)
                && HallPlan.third(x, z) == channels.third();
    }
}
