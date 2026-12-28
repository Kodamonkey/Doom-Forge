package dev.doomforge.combat.core.sim;

import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.deep.core.VhalStages;
import dev.doomforge.deep.core.VhalTuning;
import dev.doomforge.deep.core.VhalWounds;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.core.WaveRing;

/** The one of straw against Vhal. */
public final class VhalStraw extends Straw {
    /** Reads every warning, half of the time with a parry, and gets one in twelve wrong. */
    public static final Skill GOOD = new Skill(6, 0.5, 0.08, 0.02, true, false, false);
    public static final Skill AVERAGE = new Skill(8, 0.3, 0.2, 0.03, true, false, false);
    /** Never parries and never errs. */
    public static final Skill DANCER = new Skill(4, 0, 0, 0, true, false, false);
    public static final Skill MASHER = new Skill(0, 0, 0, 1, false, false, false);
    /** Stays as far as it can and shoots whenever it can. */
    public static final Skill ARCHER = new Skill(6, 0, 0.05, 0, true, false, true);

    /** A very good bow. */
    private static final double ARROW = 16;
    /** Added to when a blow began: the second answer to the same one. */
    private static final int AGAIN = 100_000_000;

    private VhalFoe vhal;
    private WaveRing heard;
    private long shootAt;

    private VhalStraw(Skill skill) { super(skill); }

    /** A whole fight in the hall, in vesperite armour. {@code echo} is how many times he has been beaten before. */
    public static Result fight(Skill skill, long seed, double weapon, int echo) {
        Gear gear = new Gear(new Weapon(Weapon.IRON.kind(), weapon), 18, 1, FLASK);
        PlayerSim p = new PlayerSim(new VhalRival(VhalTuning.defaults(), echo), gear, Rules.STRAW, seed);
        boolean won = p.run(new VhalStraw(skill));
        VhalFoe v = (VhalFoe) p.foe;
        return new Result(won, p.ticks(), Math.max(0, p.health()), v.left(), FLASK - p.flask, p.tally.hurtBy, p.tally.breaks, 0, 0,
                v.overlaps);
    }

    @Override
    void notice() {
        vhal = (VhalFoe) p.foe;
        if (vhal.wave != heard) lastGap = Double.NaN;
        heard = vhal.wave;
    }

    @Override
    void think() {
        if (skill.dodges() && react()) return;
        if (skill.dodges() && leaveFire()) return;
        if (skill.dodges() && leaveShadow()) return;
        double d = p.distance();
        if (skill.shoots()) {
            shoot(d);
            return;
        }
        if (p.drinks()) {
            p.sip();
            return;
        }
        boolean fights = vhal.stages.stage() == VhalStages.Stage.FIGHTING;
        boolean calm = !fights || d > 8 && !p.cycle.busy();
        if (skill.dodges() && p.health() < THIRSTY && p.flask > 0 && calm && !hands.striking()) {
            p.drink();
            return;
        }
        if (!fights) return;
        long left = p.staggered() ? p.staggeredUntil - p.now
                : vhal.gapes() ? p.cycle.blow().windup() + p.cycle.blow().recovery() - p.cycle.elapsed() : 0;
        boolean goes = !skill.dodges() || left > 7 || !p.cycle.busy() && p.random.nextDouble() < skill.greed();
        if (goes || hands.striking()) {
            if (d > 3) move(p.x + (p.fx - p.x), p.z + (p.fz - p.z), RUN); else hands.attack(true);
            return;
        }
        boolean weak = p.health() < THIRSTY && p.flask > 0;
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        double pull = Math.clamp((weak ? 10 : 5.2) - d, -1, 1);
        move(p.x + ux * pull + uz * 0.6, p.z + uz * pull - ux * 0.6, weak ? RUN : WALK);
    }

    private void shoot(double d) {
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        move(p.x + ux * (d < 14 ? 1 : 0) + uz, p.z + uz * (d < 14 ? 1 : 0) - ux, WALK);
        if (p.now >= shootAt && vhal.stages.hurtable()) {
            shootAt = p.now + 22;
            vhal.wound(ARROW, VhalWounds.Means.ARROW, d);
        }
    }

    /** Answers the blow under way when it is about to land. True if it takes the whole tick. */
    private boolean react() {
        Blow blow = p.blow();
        long at = read();
        int toImpact = blow == null || !p.warned() ? 99 : blow.windup() - p.cycle.elapsed();
        if (blow != null && blow.shape().kind() != BlowShape.Kind.NONE
                && p.cycle.elapsed() >= Math.min(skill.reaction(), blow.windup() - 3) && !slips) {
            boolean charges = blow.lunge().charges();
            boolean near = charges || p.distance() < blow.shape().reach() + blow.advance() + 0.4;
            if (blow.id().equals(VhalBlows.JUDGEMENT)) {
                if (toImpact == 5) hands.jump();
                return false;
            }
            if (near && toImpact <= 3 && toImpact >= 1 && decided != at) {
                if (plansParry && hands.canParry()) {
                    decided = at;
                    hands.parry();
                    p.putDown();
                    return true;
                }
                if (dash(charges)) {
                    decided = at;
                    return true;
                }
            }
            if (near && !plansParry && p.now + toImpact < hands.dashReady() + 2 && !charges) {
                hands.lower(); // Too soon for another dash: out of his reach on foot.
                move(p.x * 2 - p.fx, p.z * 2 - p.fz, RUN);
                return true;
            }
        }
        if (blow != null && blow.shape().kind() == BlowShape.Kind.CONTACT && p.cycle.phase() == StrikePhase.ACTIVE && !slips
                && p.distance() < 3.2 && decided != at + AGAIN) {
            decided = at + AGAIN;
            return dash(true);
        }
        if (vhal.echo != null && vhal.echoAt - p.now == 3 && p.random.nextDouble() >= skill.slips()) {
            if (p.random.nextDouble() < skill.parries() && hands.canParry()) {
                hands.parry();
                return true;
            }
            return dash(false);
        }
        if (vhal.wave != null && !vhal.waveSpent && hands.up() == 0) {
            double gap = Math.hypot(p.x - vhal.waveX, p.z - vhal.waveZ) - BlowShape.PLAYER_HALF_WIDTH - vhal.wave.radius(vhal.waveTick);
            double closing = Double.isNaN(lastGap) ? VhalBlows.WAVE_SPEED : Math.clamp(lastGap - gap, 0.2, 0.85);
            lastGap = gap;
            if (gap < closing * 3 && gap > -0.5 && !hands.safe() && p.random.nextDouble() >= skill.slips()) hands.jump();
        }
        return false;
    }

    /** Away from him and to the side. */
    private boolean dash(boolean aside) {
        double d = Math.max(0.01, p.distance());
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        double back = aside ? 0.1 : 0.75;
        double side = Math.sqrt(1 - back * back);
        return hands.dash(ux * back + uz * side, uz * back - ux * side);
    }

    /** Off the floor that burns or is about to. */
    private boolean leaveFire() {
        boolean on = vhal.runs(p.x, p.z);
        for (VhalFoe.Mark m : vhal.marks) on |= m.age >= Math.min(8, m.warn - 4) && m.covers(p.x, p.z, hands.up());
        if (!on) return false;
        double best = 0;
        double toX = p.x;
        double toZ = p.z;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            for (double far = 1; far <= 8; far += 1) {
                double x = p.x + Math.sin(a) * far;
                double z = p.z + Math.cos(a) * far;
                if (Math.hypot(x, z) > VhalFoe.RIM || Math.hypot(x, z) < 3) continue;
                if (!vhal.burns(x, z) && 10 - far > best) {
                    best = 10 - far;
                    toX = x;
                    toZ = z;
                }
            }
        }
        hands.lower();
        p.putDown();
        move(toX, toZ, RUN);
        return true;
    }

    /** Too tired to dash through the cut of his shadow: out of its reach on foot. */
    private boolean leaveShadow() {
        double dx = p.x - vhal.echoX;
        double dz = p.z - vhal.echoZ;
        if (vhal.echo == null || hands.breath() >= 3 || Math.hypot(dx, dz) > vhal.echo.shape().reach() + 0.5) return false;
        hands.lower();
        p.putDown();
        move(p.x + dx, p.z + dz, RUN);
        return true;
    }

    private void move(double x, double z, double speed) {
        double dx = x - p.x;
        double dz = z - p.z;
        double far = Math.hypot(dx, dz);
        if (far <= 0.01) {
            vhal.carry(0, 0);
            return;
        }
        // Nobody walks into the fire with their eyes open.
        if (skill.dodges() && !vhal.burns(p.x, p.z) && vhal.burns(p.x + dx / far * 0.6, p.z + dz / far * 0.6)) return;
        vhal.carry(dx / far * Math.min(speed, far), dz / far * Math.min(speed, far));
    }
}
