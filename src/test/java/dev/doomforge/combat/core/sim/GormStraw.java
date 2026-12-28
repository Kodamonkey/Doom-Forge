package dev.doomforge.combat.core.sim;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.rival.core.GormBlows;
import dev.doomforge.rival.core.GormRain;

/** The one of straw against Gorm. */
public final class GormStraw extends Straw {
    /** Reads every warning, takes the charge to a pillar and gets one in twelve wrong. */
    public static final Skill GOOD = new Skill(6, 0.3, 0.08, 0, true, true, false);
    public static final Skill AVERAGE = new Skill(8, 0.2, 0.2, 0, true, true, false);
    /** Never errs and never parries. */
    public static final Skill DANCER = new Skill(5, 0, 0, 0, true, true, false);
    /** Avoids everything but never thinks of the pillars. */
    public static final Skill BLIND = new Skill(6, 0.3, 0.08, 0, true, false, false);
    public static final Skill MASHER = new Skill(0, 0, 0, 0, false, false, false);

    private GormFoe gorm;
    private boolean slipsWave;

    private GormStraw(Skill skill) { super(skill); }

    /** A whole fight in his hall. The numbers of the player are those of the mod, in iron. */
    public static Result fight(Skill skill, long seed, double weapon) {
        Gear gear = new Gear(new Weapon(Weapon.IRON.kind(), weapon), 15, 0, FLASK);
        PlayerSim p = new PlayerSim(GormRival.defaults(), gear, Rules.STRAW, seed);
        boolean won = p.run(new GormStraw(skill));
        GormFoe g = (GormFoe) p.foe;
        return new Result(won, p.ticks(), Math.max(0, p.health()), g.health(), FLASK - p.flask, p.tally.hurtBy, g.opened,
                g.charges, g.pillars.size(), 0);
    }

    @Override
    void notice() {
        gorm = (GormFoe) p.foe;
        if (gorm.waveAt != p.now) return;
        lastGap = 0;
        slipsWave = p.random.nextDouble() < skill.slips();
    }

    @Override
    void think() {
        if (skill.dodges() && react()) return;
        if (skill.dodges() && leaveSlag()) return;
        if (p.drinks()) {
            p.sip();
            return;
        }
        double d = p.distance();
        long left = p.staggeredUntil - p.now;
        if (!skill.dodges() || left > 12 || hands.striking()) {
            attack(d);
            return;
        }
        if (p.health() < THIRSTY && p.flask > 0 && d > 6.5 && !p.cycle.busy()) {
            p.drink();
            return;
        }
        // Between two of his blows there is time for one of ours; the rest of it, far enough to be charged and beside a pillar.
        boolean rests = p.resting() && p.cycle.blow().windup() + p.cycle.activeTicks() + p.cycle.blow().recovery() - p.cycle.elapsed() > 14;
        if (rests && p.health() >= 9 && d < 6) {
            attack(d);
            return;
        }
        double[] to = post();
        walkTo(to[0], to[1], d < 6 ? RUN : WALK);
    }

    /** Where to wait for him: with a pillar behind, or just away from him. */
    private double[] post() {
        double[] best = null;
        double least = 99;
        if (skill.baits()) {
            for (double[] o : gorm.pillars) {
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
        return gorm.ground.within(p.x + ux * pull + uz * 0.8, p.z + uz * pull - ux * 0.8, 0.4);
    }

    private void attack(double d) {
        if (d > 3.2) walkTo(p.fx, p.fz, RUN); else hands.attack(true);
    }

    /** Answers the blow under way when it is about to land. True if it takes the whole tick. */
    private boolean react() {
        Blow blow = p.blow();
        long at = read();
        if (gorm.waveAt >= 0 && !gorm.waveSpent && !slipsWave && hands.up() == 0 && p.now - gorm.waveAt > 0) {
            double gap = Math.hypot(p.x - gorm.waveX, p.z - gorm.waveZ) - BlowShape.PLAYER_HALF_WIDTH
                    - GormBlows.WAVE.radius((int) (p.now - gorm.waveAt));
            double closing = Math.clamp(lastGap - gap, 0.2, 0.8);
            lastGap = gap;
            if (gap < closing * 3.2 && gap > -0.5) hands.jump();
        }
        boolean stomps = blow != null && blow.id().startsWith(GormBlows.STOMP);
        // A jump taken under his foot ends where it began: going away in the air is landing on the wave.
        if (hands.up() > 0 && stomps) return true;
        if (blow == null || slips || p.cycle.elapsed() < skill.reaction()) return false;
        int toImpact = p.warned() ? blow.windup() - p.cycle.elapsed() : 99;
        if (blow.lunge().charges()) return sidestep(at);
        if (blow.shape().kind() == BlowShape.Kind.NONE || toImpact > 40) return false;
        if (stomps) {
            if (p.distance() < blow.shape().reach() && toImpact == 2) hands.jump();
            return false;
        }
        if (p.distance() >= blow.shape().reach() + blow.advance() + 0.4) return false;
        double d = Math.max(0.01, p.distance());
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        if (toImpact <= 3 && decided != at) {
            decided = at;
            if (plansParry && hands.canParry()) {
                hands.parry();
                return true;
            }
            if (hands.dash(ux, uz)) return true;
        }
        if (toImpact > 16) return false;
        hands.lower(); // Out of his arm on foot, and a dash for the last step.
        walkTo(p.x + ux * 3, p.z + uz * 3, RUN);
        return true;
    }

    /** First to where a pillar is behind; then, when he can no longer turn, out of his way. */
    private boolean sidestep(long at) {
        if (p.cycle.phase() == StrikePhase.RECOVERY) return false;
        hands.lower();
        p.putDown();
        if (p.warned() && !p.cycle.locked()) {
            double[] to = post();
            walkTo(to[0], to[1], RUN);
            return true;
        }
        BlowShape.Spot spot = p.spot(p.x, p.z, 0, 0);
        if (spot.ahead() < -1 || Math.abs(spot.aside()) > 2.4) return true;
        double way = spot.aside() >= 0 ? 1 : -1;
        if (!gorm.holds(p.x + gorm.facingZ * way * 1.2, p.z - gorm.facingX * way * 1.2)) way = -way;
        if (spot.ahead() < 4.5 && decided != at) {
            decided = at;
            if (hands.dash(gorm.facingZ * way, -gorm.facingX * way)) return true;
        }
        walkTo(p.x + gorm.facingZ * way * 2, p.z - gorm.facingX * way * 2, RUN);
        return true;
    }

    /** Off the floor that burns or is about to. */
    private boolean leaveSlag() {
        if (hands.up() > 0 || !hot(p.x, p.z)) return false;
        double best = 99;
        double x = p.x;
        double z = p.z;
        for (int i = 0; i < 24; i++) {
            for (double far = 0.5; far <= 6; far += 0.5) {
                double a = p.x + Math.sin(i * Math.PI / 12) * far;
                double c = p.z + Math.cos(i * Math.PI / 12) * far;
                if (far < best && gorm.ground.holds(a, c, 0.4) && !hot(a, c) && gorm.holds(a, c)) {
                    best = far;
                    x = a;
                    z = c;
                }
            }
        }
        hands.lower();
        walkTo(x, z, RUN);
        return true;
    }

    private boolean hot(double x, double z) {
        for (GormFoe.Mark m : gorm.marks) {
            if (p.now - m.born() >= Math.min(8, skill.reaction() + 2) && Math.hypot(x - m.x(), z - m.z()) <= GormRain.RADIUS + 0.15) {
                return true;
            }
        }
        return false;
    }

    private void walkTo(double x, double z, double speed) {
        double dx = x - p.x;
        double dz = z - p.z;
        double far = Math.hypot(dx, dz);
        if (far < 0.05) return;
        double go = Math.min(speed, far);
        dx = dx / far * go;
        dz = dz / far * go;
        boolean burning = hot(p.x, p.z);
        // Nobody walks into the fire with their eyes open, nor into a pillar: around it.
        for (double turn : new double[] {0, 0.5, -0.5, 1, -1, 1.6, -1.6}) {
            double a = dx * Math.cos(turn) - dz * Math.sin(turn);
            double c = dx * Math.sin(turn) + dz * Math.cos(turn);
            boolean burns = skill.dodges() && !burning && hot(p.x + a * 2, p.z + c * 2);
            if (!burns && gorm.holds(p.x + a, p.z + c)) {
                gorm.carry(a, c);
                return;
            }
        }
    }
}
