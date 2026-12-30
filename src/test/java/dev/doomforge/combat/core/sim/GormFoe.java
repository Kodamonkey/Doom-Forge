package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.DefenseAward;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.GormBlows;
import dev.doomforge.rival.core.GormCrust;
import dev.doomforge.rival.core.GormGround;
import dev.doomforge.rival.core.GormMind;
import dev.doomforge.rival.core.GormRain;
import dev.doomforge.rival.core.GormTuning;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.Senses;
import java.util.ArrayList;
import java.util.List;

/** The colossus of the foundry: his own feet, his six pillars, his wave and his rain, as {@code Gorm} of the game. */
final class GormFoe extends Foe {
    /** A bit more than half of his width: he does not fit where the wall touches him. */
    private static final double BODY = 1;
    private static final double TURN = 6;
    private static final double STEPS_UP_TO = 1.3;
    private static final int PAUSE = 10;
    /** The most that a parry throws him back for. */
    private static final int THROWN_BACK = 30;
    /** Most of a player that does not fit beside a pillar, and beside the wall. */
    private static final double GRAZES = 0.05;
    private static final double WALL = 0.3;

    record Mark(double x, double z, long born) {
        /** Ticks since the ball came down; below 0 while it falls. */
        long burning(long now) { return now - born - GormRain.FALL; }
    }

    private final GormTuning tuning;
    private final GormMind mind;
    private final GormBlows blows;
    final GormGround ground = new GormGround(15);
    final List<double[]> pillars = new ArrayList<>(GormGround.sixPillars());
    final List<Mark> marks = new ArrayList<>();
    private double yaw;
    private double health;
    private boolean struck;
    private long openUntil = -1;
    private long freeAt;
    private boolean ran;
    private int balls;
    private long ballAt;
    /** Where the last wave began, and when; -1 once it is gone. */
    long waveAt = -1;
    double waveX;
    double waveZ;
    /** It has already caught the player. */
    boolean waveSpent;
    int charges;
    int opened;

    GormFoe(PlayerSim p, GormTuning tuning, GormMind mind) {
        super(p);
        this.tuning = tuning;
        this.mind = mind;
        blows = mind.blows();
        health = tuning.body().health();
        p.fx = 0;
        p.fz = 0;
        p.x = 0;
        p.z = -13;
        turnTo(0);
    }

    // His half of a tick.

    @Override
    void tick() {
        act();
        burn();
    }

    private void act() {
        mind.feel(health / tuning.body().health());
        rain();
        Senses s = new Senses(p.distance(), sees(p.x, p.z), front(), p.hands.swing(), p.hands.lands(), 3.6, p.drinks(), false,
                false, false, true);
        if (p.staggered() || p.cycle.busy()) {
            mind.endure(p.now, s, p.staggered());
            if (!p.staggered()) advance();
            return;
        }
        Plan plan = mind.think(p.now, s);
        if (plan.attack() != null && p.now >= freeAt) {
            mind.began(plan.attack(), p.now);
            p.cycle.begin(plan.attack());
            struck = false;
            return;
        }
        turn();
        if (plan.feet() == Plan.Feet.CLOSE_IN) walk(tuning.body().rush() / 20 * p.rules.pace());
    }

    /** Nothing stands between him and there. */
    private boolean sees(double x, double z) {
        for (double[] o : pillars) {
            for (int i = 1; i < 24; i++) {
                double a = p.fx + (x - p.fx) * i / 24 - o[0];
                double c = p.fz + (z - p.fz) * i / 24 - o[1];
                if (Math.abs(a) < GormGround.PILLAR && Math.abs(c) < GormGround.PILLAR) return false;
            }
        }
        return true;
    }

    private void walk(double speed) {
        double d = Math.max(0.01, p.distance());
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        if (!go(ux * speed, uz * speed) && !go(uz * speed, -ux * speed)) go(-uz * speed, ux * speed);
    }

    private boolean go(double x, double z) {
        if (!ground.holds(p.fx + x, p.fz + z, BODY) || pillar(p.fx + x, p.fz + z, BODY - 0.25) >= 0) return false;
        p.fx += x;
        p.fz += z;
        return true;
    }

    private int pillar(double x, double z, double half) {
        for (int i = 0; i < pillars.size(); i++) {
            if (GormGround.touches(x - pillars.get(i)[0], z - pillars.get(i)[1], half)) return i;
        }
        return -1;
    }

    private void turn() {
        double off = Math.IEEEremainder(Math.atan2(p.x - p.fx, p.z - p.fz) - yaw, 2 * Math.PI);
        turnTo(yaw + Math.clamp(off, -Math.toRadians(TURN), Math.toRadians(TURN)));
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
        if (!p.cycle.locked()) turn();
        if (p.cycle.stepping()) {
            double step = Math.min(p.rules.pace() * blow.advance() / Blow.STEP_TICKS, Math.max(0, p.distance() - STEPS_UP_TO));
            go(facingX * step, facingZ * step);
        }
        boolean active = event == StrikeCycle.Event.LANDS || event == StrikeCycle.Event.HITTING;
        if (active && blow.lunge().charges()) run(blow);
        if (active && p.cycle.busy() && !struck) {
            ran |= blow.lunge().charges();
            struck = reaches(blow, p.hands.up(), p.hands.height());
            p.land(blow, struck);
            if (!p.cycle.busy()) return;
        }
        if (event == StrikeCycle.Event.LANDS && blow.id().startsWith(GormBlows.STOMP)) {
            waveAt = p.now;
            waveX = p.fx;
            waveZ = p.fz;
            waveSpent = false;
        } else if (event == StrikeCycle.Event.LANDS && blow.id().equals(GormBlows.RAIN)) {
            balls = GormRain.balls(mind.loose());
            ballAt = p.now;
        }
    }

    private void run(Blow blow) {
        double x = p.fx + facingX * blow.lunge().speed();
        double z = p.fz + facingZ * blow.lunge().speed();
        int hit = pillar(x, z, BODY);
        if (hit >= 0) {
            charges++;
            pillars.remove(hit);
            p.cycle.cut();
            ran = false;
            kneel(mind.crashed(p.now));
        } else if (!ground.holds(x, z, BODY)) {
            p.cycle.endActive();
        } else {
            p.fx = x;
            p.fz = z;
        }
    }

    private void kneel(int ticks) {
        if (ticks <= 0) return;
        opened++;
        openUntil = p.now + ticks;
        p.staggeredUntil = Math.max(p.staggeredUntil, openUntil);
    }

    private void over(boolean cut) {
        p.cycle.cut();
        freeAt = p.now + PAUSE;
        mind.ended(cut, p.now);
        if (ran && !cut) {
            charges++;
            kneel(mind.missed(pillars.size(), p.now));
        }
        ran = false;
    }

    private void rain() {
        if (balls <= 0 || p.now < ballAt) return;
        balls--;
        ballAt = p.now + GormRain.APART;
        double[] at = GormRain.next(p.x, p.z, 0, 0, marks.stream().map(m -> new double[] {m.x, m.z}).toList(), ground, p::luck);
        if (at != null) marks.add(new Mark(at[0], at[1], p.now));
    }

    /** What he leaves on the floor. */
    private void burn() {
        if (waveAt >= 0) {
            int tick = (int) (p.now - waveAt);
            if (tick > 0 && GormBlows.WAVE.over(tick)) {
                waveAt = -1;
            } else if (tick > 0 && !waveSpent && GormBlows.WAVE.touches(tick, Math.hypot(p.x - waveX, p.z - waveZ),
                    BlowShape.PLAYER_HALF_WIDTH, p.hands.up())) {
                waveSpent = true;
                p.harm(blows.wave());
            }
        }
        marks.removeIf(m -> m.burning(p.now) > GormRain.EMBERS);
        for (Mark m : marks) {
            long burning = m.burning(p.now);
            if (burning >= 0 && burning % 10 == 0 && Math.hypot(p.x - m.x, p.z - m.z) <= GormRain.RADIUS && p.hands.up() < 0.9) {
                p.harm(burning == 0 ? blows.ball() : blows.embers());
            }
        }
    }

    // What there is to see.

    @Override
    boolean lumbers() { return true; }

    @Override
    Ring ring() {
        return waveAt < 0 || waveSpent ? null
                : new Ring(waveAt, waveX, waveZ, GormBlows.WAVE.radius((int) (p.now - waveAt)), GormBlows.WAVE.speed());
    }

    @Override
    boolean hot(double x, double z, int after) {
        for (Mark m : marks) {
            if (p.now - m.born >= after && Math.hypot(x - m.x, z - m.z) <= GormRain.RADIUS + 0.15) return true;
        }
        return false;
    }

    /** With the nearest pillar behind; without any, far enough for him to run. */
    @Override
    double[] post() { return post(true); }

    double[] post(boolean behind) {
        double[] best = null;
        double least = 99;
        if (behind) {
            for (double[] o : pillars) {
                double ox = o[0] - p.fx;
                double oz = o[1] - p.fz;
                double far = Math.hypot(ox, oz);
                if (far < 6) continue;
                double x = o[0] - ox / far * 2.6;
                double z = o[1] - oz / far * 2.6;
                double way = Math.hypot(x - p.x, z - p.z);
                if (way < least) {
                    least = way;
                    best = new double[] {x, z};
                }
            }
        }
        if (best != null) return best;
        double d = Math.max(0.01, p.distance());
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        double pull = Math.clamp(8 - d, -1, 1);
        return ground.within(p.x + ux * pull + uz * 0.8, p.z + uz * pull - ux * 0.8, 0.4);
    }

    // What is done to him.

    @Override
    boolean reaches(Blow blow, double up, double height) {
        if (blow.shape().kind() == BlowShape.Kind.CONTACT) {
            return Math.max(Math.abs(p.x - p.fx), Math.abs(p.z - p.fz)) < BODY + BlowShape.PLAYER_HALF_WIDTH + blow.shape().reach();
        }
        return super.reaches(blow, up, height) && sees(p.x, p.z);
    }

    @Override
    double health() { return health; }

    @Override
    Answer answer(Hit hit) { return mind.answer(hit, p.now); }

    @Override
    void hurt(double damage, BlowKind kind) {
        GormCrust.Way way = kind == BlowKind.CRITICAL ? GormCrust.Way.CRITICAL : kind == BlowKind.PLUNGE ? GormCrust.Way.PLUNGE
                : GormCrust.Way.PLAIN;
        double armor = Math.clamp(tuning.body().armor() - damage / 2, tuning.body().armor() / 5, 20);
        BlowShape.Spot from = p.spot(p.x, p.z, 0, tall());
        health -= Math.min(tuning.mostPerHit(), damage * (1 - armor / 25)
                * GormCrust.share(tuning, p.now < openUntil, way, GormCrust.behind(from.ahead(), from.aside())));
    }

    @Override
    void parried(Blow blow, Parry how) { stagger(p.guards.staggerTicks()); }

    /** Nothing that he does and nobody stops leaves him open. */
    @Override
    void stepped(DefenseAward award) { stagger(award.opens()); }

    /** Only his own weight brings him to his knees; a parry in the moment of the blow throws his arm back. */
    private void stagger(int ticks) {
        if (!p.cycle.busy() || p.cycle.phase() != StrikePhase.ACTIVE || !p.cycle.blow().parryable() || ticks <= 0) return;
        over(true);
        p.staggeredUntil = Math.max(p.staggeredUntil, p.now + Math.min(ticks, THROWN_BACK));
    }

    @Override
    boolean broken() { return false; }

    @Override
    boolean front() {
        BlowShape.Spot at = p.spot(p.x, p.z, 0, 0);
        return at.ahead() >= 0.5 * p.distance();
    }

    @Override
    double half() { return 0.975; }

    @Override
    double tall() { return 3.4; }

    @Override
    boolean pushable() { return false; }

    @Override
    boolean holds(double x, double z) { return pillar(x, z, GRAZES) < 0 && ground.holds(x, z, WALL); }
}
