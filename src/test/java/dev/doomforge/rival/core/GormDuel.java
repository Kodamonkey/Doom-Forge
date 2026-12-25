package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * A whole fight in the hall of the foundry without the game: his own rules against a player of straw who only knows how
 * to run, jump, dash, parry, strike and drink. Numbers of the player are those of the mod, in iron.
 */
final class GormDuel {
    /** Who fights. Shares go from 0 to 1. */
    record Skill(int reaction, double parries, double slips, boolean dodges, boolean baits, boolean stays) {
        /** Reads every warning, takes the charge to a pillar and gets one in twelve wrong. */
        static final Skill GOOD = new Skill(6, 0.3, 0.08, true, true, false);
        static final Skill AVERAGE = new Skill(8, 0.2, 0.2, true, true, false);
        /** Never errs and never parries. */
        static final Skill DANCER = new Skill(5, 0, 0, true, true, false);
        /** Avoids everything but never thinks of the pillars. */
        static final Skill BLIND = new Skill(6, 0.3, 0.08, true, false, false);
        static final Skill MASHER = new Skill(0, 0, 0, false, false, true);
    }

    record Result(boolean won, int ticks, double healthLeft, double bossLeft, int drinks, Map<String, Integer> hurtBy,
            int charges, int opened, int pillarsLeft) {
        double seconds() { return ticks / 20.0; }
    }

    private record Mark(double x, double z, int born) {}

    private static final double RUN = 0.28;
    private static final double WALK = 0.216;
    private static final double BODY = 1;
    private static final int[] SWING_TICKS = {8, 8, 12};
    private static final int[] SWING_LANDS = {3, 3, 5};
    private static final double[] SWING_SHARE = {0.75, 0.75, 1.1};
    private static final double[] JUMP = {0, 0.42, 0.75, 1.0, 1.17, 1.25, 1.24, 1.16, 1.0, 0.75, 0.42, 0};
    private static final int NEVER = -1000;

    private final Skill skill;
    private final double weapon;
    private final SplittableRandom dice;
    private final GormTuning tuning = GormTuning.defaults();
    private final GormGround ground = new GormGround(15);
    private final List<double[]> pillars = new ArrayList<>(GormGround.sixPillars());
    private final StrikeCycle cycle = new StrikeCycle();
    private final GormMind mind;
    private final GormBlows blows;
    private final List<Mark> marks = new ArrayList<>();
    private final Map<String, Integer> hurtBy = new HashMap<>();

    private double bx, bz, yaw;
    private double boss = tuning.body().health();
    private boolean struck;
    private int openUntil = NEVER, freeAt, staggerUntil = NEVER;
    private int waveAt = NEVER;
    private double wx, wz, lastGap;
    private boolean waveHit;
    private int balls, ballAt;
    private int charges, opened;
    private boolean charged;

    private double px = 0, pz = -13;
    private double health = 20, stamina = 15;
    private int staminaAt, dashUntil = NEVER, safeUntil = NEVER, dashReady, jumped = NEVER, parryUntil = NEVER, parryReady;
    private double dashX, dashZ;
    private int swing = -1, swingTick, comboHit, comboUntil, streak, drinkLeft, flask = 4, invulnerable;
    private boolean critical;
    private int now;
    private int seenBlow = NEVER, decided = NEVER;
    private boolean plansParry, slips, slipsWave;

    GormDuel(Skill skill, long seed, double weapon) {
        this.skill = skill;
        this.weapon = weapon;
        SplittableRandom root = new SplittableRandom(seed);
        dice = root.split();
        SplittableRandom his = root.split();
        mind = new GormMind(tuning, () -> (float) his.nextDouble(), 0);
        blows = mind.blows();
    }

    Result play(int most) {
        for (now = 1; now < most && health > 0 && boss > 0; now++) {
            bossTick();
            hazards();
            playerTick();
        }
        return new Result(boss <= 0, now, Math.max(0, health), boss, 4 - flask, hurtBy, charges, opened, pillars.size());
    }

    // The colossus.

    private double distance() { return Math.hypot(px - bx, pz - bz); }

    private double up() {
        int t = now - jumped;
        return t >= 0 && t < JUMP.length ? JUMP[t] : 0;
    }

    /** Nothing stands between both. */
    private boolean sees(double x, double z) {
        for (double[] p : pillars) {
            for (int i = 1; i < 24; i++) {
                double a = bx + (x - bx) * i / 24 - p[0], c = bz + (z - bz) * i / 24 - p[1];
                if (Math.abs(a) < GormGround.PILLAR && Math.abs(c) < GormGround.PILLAR) return false;
            }
        }
        return true;
    }

    private void bossTick() {
        mind.feel(boss / tuning.body().health());
        rain();
        double dx = px - bx, dz = pz - bz;
        double ahead = dx * Math.sin(yaw) + dz * Math.cos(yaw), aside = dx * Math.cos(yaw) - dz * Math.sin(yaw);
        Senses s = new Senses(distance(), sees(px, pz), ahead >= 0.5 * distance(), 0, 0, 3.6, drinkLeft > 0, false, false, false, true);
        boolean staggered = now < openUntil || now < staggerUntil;
        if (staggered || cycle.busy()) {
            mind.endure(now, s, staggered);
            if (!staggered) strike();
            return;
        }
        Plan plan = mind.think(now, s);
        if (plan.attack() != null && now >= freeAt) {
            mind.began(plan.attack(), now);
            cycle.begin(plan.attack());
            struck = false;
            return;
        }
        turn(6);
        if (plan.feet() == Plan.Feet.CLOSE_IN) walk(tuning.body().rush() / 20);
    }

    private void walk(double speed) {
        double d = Math.max(0.01, distance());
        double ux = (px - bx) / d, uz = (pz - bz) / d;
        if (!go(ux * speed, uz * speed) && !go(uz * speed, -ux * speed)) go(-uz * speed, ux * speed);
    }

    private boolean go(double x, double z) {
        if (!ground.holds(bx + x, bz + z, BODY) || pillar(bx + x, bz + z, BODY - 0.25) >= 0) return false;
        bx += x;
        bz += z;
        return true;
    }

    private int pillar(double x, double z, double half) {
        for (int i = 0; i < pillars.size(); i++) {
            if (GormGround.touches(x - pillars.get(i)[0], z - pillars.get(i)[1], half)) return i;
        }
        return -1;
    }

    private void turn(double most) {
        double off = Math.IEEEremainder(Math.atan2(px - bx, pz - bz) - yaw, 2 * Math.PI);
        yaw += Math.clamp(off, -Math.toRadians(most), Math.toRadians(most));
    }

    private void strike() {
        StrikeCycle.Event event = cycle.tick();
        if (event == StrikeCycle.Event.OVER) {
            over(false);
            return;
        }
        if (event == StrikeCycle.Event.NEXT) struck = false;
        Blow blow = cycle.blow();
        if (!cycle.locked()) turn(6);
        if (cycle.stepping()) {
            double step = Math.min(blow.advance() / Blow.STEP_TICKS, Math.max(0, distance() - 1.3));
            go(Math.sin(yaw) * step, Math.cos(yaw) * step);
        }
        boolean active = event == StrikeCycle.Event.LANDS || event == StrikeCycle.Event.HITTING;
        if (active && blow.lunge().charges()) run(blow);
        if (active && cycle.busy() && !struck && reaches(blow)) {
            struck = true;
            harm(blow);
            if (!cycle.busy()) return;
        }
        if (event == StrikeCycle.Event.LANDS && blow.id().startsWith(GormBlows.STOMP)) {
            waveAt = now;
            wx = bx;
            wz = bz;
            waveHit = false;
            lastGap = 0;
            slipsWave = dice.nextDouble() < skill.slips();
        } else if (event == StrikeCycle.Event.LANDS && blow.id().equals(GormBlows.RAIN)) {
            balls = GormRain.balls(mind.loose());
            ballAt = now;
        }
    }

    private void run(Blow blow) {
        double x = Math.sin(yaw) * blow.lunge().speed(), z = Math.cos(yaw) * blow.lunge().speed();
        int hit = pillar(bx + x, bz + z, BODY);
        if (hit >= 0) {
            charges++;
            opened++;
            pillars.remove(hit);
            cycle.cut();
            charged = false;
            openUntil = now + mind.crashed(now);
        } else if (!ground.holds(bx + x, bz + z, BODY)) {
            cycle.endActive();
        } else {
            bx += x;
            bz += z;
        }
    }

    private void over(boolean cut) {
        cycle.cut();
        freeAt = now + 10;
        mind.ended(cut, now);
        if (charged && !cut) {
            charges++;
            int open = mind.missed(pillars.size(), now);
            if (open > 0) {
                opened++;
                openUntil = now + open;
            }
        }
        charged = false;
    }

    private boolean reaches(Blow blow) {
        double dx = px - bx, dz = pz - bz;
        charged |= blow.lunge().charges();
        if (blow.shape().kind() == BlowShape.Kind.CONTACT) return Math.max(Math.abs(dx), Math.abs(dz)) < BODY + 0.3 + 0.2;
        BlowShape.Spot spot = new BlowShape.Spot(dx * Math.sin(yaw) + dz * Math.cos(yaw), dx * Math.cos(yaw) - dz * Math.sin(yaw),
                up(), 1.8, 0.3);
        return blow.shape().catches(spot, 3.4) && sees(px, pz);
    }

    private void rain() {
        if (balls > 0 && now >= ballAt) {
            balls--;
            ballAt = now + GormRain.APART;
            double[] at = GormRain.next(px, pz, 0, 0, marks.stream().map(m -> new double[] {m.x, m.z}).toList(), ground,
                    () -> (float) dice.nextDouble());
            if (at != null) marks.add(new Mark(at[0], at[1], now));
        }
    }

    // What hurts.

    private void hazards() {
        if (waveAt > NEVER) {
            int tick = now - waveAt;
            if (tick > 0 && GormBlows.WAVE.over(tick)) waveAt = NEVER;
            else if (tick > 0 && !waveHit && GormBlows.WAVE.touches(tick, Math.hypot(px - wx, pz - wz), 0.3, up())) {
                waveHit = true;
                harm(blows.wave());
            }
        }
        marks.removeIf(m -> now - m.born > GormRain.FALL + GormRain.EMBERS);
        for (Mark m : marks) {
            int burning = now - m.born - GormRain.FALL;
            if (burning >= 0 && burning % 10 == 0 && Math.hypot(px - m.x, pz - m.z) <= GormRain.RADIUS && up() < 0.9) {
                harm(burning == 0 ? blows.ball() : blows.embers());
            }
        }
    }

    private void harm(Blow blow) {
        if (now < safeUntil) return;
        if (blow.parryable() && now <= parryUntil) {
            streak = 3;
            parryReady = now + 10;
            over(true);
            staggerUntil = now + 30;
            return;
        }
        if (now < invulnerable) return;
        invulnerable = now + 10;
        double armor = Math.clamp(15 - blow.damage() / 2, 3, 20);
        health -= blow.damage() * (1 - armor / 25);
        hurtBy.merge(blow.id(), 1, Integer::sum);
        streak = 0;
        swing = -1;
        drinkLeft = 0;
    }

    // The player.

    private void playerTick() {
        if (now >= staminaAt) stamina = Math.min(15, stamina + 0.15);
        if (now < dashUntil) {
            step(dashX, dashZ);
            return;
        }
        if (swing >= 0) swingTick();
        if (skill.dodges() && react()) return;
        if (skill.dodges() && leaveSlag()) return;
        if (drinkLeft > 0) {
            if (--drinkLeft == 0) {
                flask--;
                health = Math.min(20, health + 8);
            }
            return;
        }
        double d = distance();
        int left = Math.max(openUntil, staggerUntil) - now;
        if (!skill.dodges() || left > 12 || swing >= 0) {
            attack(d);
            return;
        }
        if (health < 11 && flask > 0 && d > 6.5 && !cycle.busy()) {
            drinkLeft = 24;
            return;
        }
        // Between two of his blows there is time for one of ours; the rest of it, far enough to be charged and beside a pillar.
        boolean rests = cycle.busy() && cycle.phase() == StrikePhase.RECOVERY
                && cycle.blow().windup() + cycle.activeTicks() + cycle.blow().recovery() - cycle.elapsed() > 14;
        if (rests && health >= 9 && d < 6) {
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
        for (double[] p : skill.baits() ? pillars : List.<double[]>of()) {
            double fx = p[0] - bx, fz = p[1] - bz, far = Math.hypot(fx, fz);
            if (far < 6) continue;
            double x = p[0] - fx / far * 2.6, z = p[1] - fz / far * 2.6;
            double way = Math.hypot(x - px, z - pz);
            if (way < least) {
                least = way;
                best = new double[] {x, z};
            }
        }
        if (best != null) return best;
        double d = Math.max(0.01, distance());
        double ux = (px - bx) / d, uz = (pz - bz) / d, pull = Math.clamp(8 - d, -1, 1);
        return ground.within(px + ux * pull + uz * 0.8, pz + uz * pull - ux * 0.8, 0.4);
    }

    private void attack(double d) {
        if (d > 3.2) walkTo(bx, bz, RUN);
        else if (swing < 0) begin();
    }

    private void begin() {
        swing = now <= comboUntil ? comboHit : 0;
        comboHit = (swing + 1) % 3;
        swingTick = 0;
        critical = streak >= 3 && stamina >= 4;
        if (critical) {
            stamina -= 4;
            staminaAt = now + 20;
            streak = 0;
            swing = 2;
        }
    }

    private void swingTick() {
        swingTick++;
        if (swingTick == (critical ? 6 : SWING_LANDS[swing]) && distance() < 3.6) {
            wound(weapon * (critical ? 2 : SWING_SHARE[swing]), critical ? GormCrust.Way.CRITICAL : GormCrust.Way.PLAIN);
            if (!critical) streak++;
        }
        if (swingTick >= (critical ? 16 : SWING_TICKS[swing])) {
            swing = -1;
            comboUntil = now + 10;
        }
    }

    private void wound(double damage, GormCrust.Way way) {
        double armor = Math.clamp(tuning.body().armor() - damage / 2, tuning.body().armor() / 5, 20);
        double dx = px - bx, dz = pz - bz;
        boolean behind = GormCrust.behind(dx * Math.sin(yaw) + dz * Math.cos(yaw), dx * Math.cos(yaw) - dz * Math.sin(yaw));
        boss -= Math.min(tuning.mostPerHit(), damage * (1 - armor / 25) * GormCrust.share(tuning, now < openUntil, way, behind));
    }

    /** Reads the warning under way and answers when it is about to land. True if it takes the whole tick. */
    private boolean react() {
        Blow blow = cycle.busy() ? cycle.blow() : null;
        int at = blow == null ? NEVER : now - cycle.elapsed();
        if (blow != null && at != seenBlow) {
            seenBlow = at;
            plansParry = blow.parryable() && dice.nextDouble() < skill.parries();
            slips = dice.nextDouble() < skill.slips();
        }
        if (waveAt > NEVER && !waveHit && !slipsWave && up() == 0 && now - waveAt > 0) {
            double gap = Math.hypot(px - wx, pz - wz) - 0.3 - GormBlows.WAVE.radius(now - waveAt);
            double closing = Math.clamp(lastGap - gap, 0.2, 0.8);
            lastGap = gap;
            if (gap < closing * 3.2 && gap > -0.5) jumped = now;
        }
        // A jump taken under his foot ends where it began: going away in the air is landing on the wave.
        if (up() > 0 && blow != null && blow.id().startsWith(GormBlows.STOMP)) return true;
        if (blow == null || slips || cycle.elapsed() < skill.reaction()) return false;
        int toImpact = cycle.phase() == StrikePhase.WINDUP ? blow.windup() - cycle.elapsed() : 99;
        if (blow.lunge().charges()) return sidestep(toImpact, at);
        if (blow.shape().kind() == BlowShape.Kind.NONE || toImpact > 40) return false;
        boolean near = distance() < blow.shape().reach() + blow.advance() + 0.4;
        if (blow.id().startsWith(GormBlows.STOMP)) {
            if (distance() < blow.shape().reach() && toImpact == 2) jumped = now;
            return false;
        }
        if (!near) return false;
        if (toImpact <= 3 && decided != at) {
            decided = at;
            if (plansParry && now >= parryReady) {
                parryUntil = now + 5;
                parryReady = now + 20;
                swing = -1;
                return true;
            }
            if (dash(false)) return true;
        }
        if (toImpact <= 16) {
            // Out of his arm on foot, and a dash for the last step.
            swing = -1;
            double d = Math.max(0.01, distance());
            walkTo(px + (px - bx) / d * 3, pz + (pz - bz) / d * 3, RUN);
            return true;
        }
        return false;
    }

    /** First to where a pillar is behind; then, when he can no longer turn, out of his way. */
    private boolean sidestep(int toImpact, int at) {
        if (cycle.phase() == StrikePhase.RECOVERY) return false;
        swing = -1;
        drinkLeft = 0;
        if (cycle.phase() == StrikePhase.WINDUP && !cycle.locked()) {
            double[] to = post();
            walkTo(to[0], to[1], RUN);
            return true;
        }
        double dx = px - bx, dz = pz - bz;
        double ahead = dx * Math.sin(yaw) + dz * Math.cos(yaw), aside = dx * Math.cos(yaw) - dz * Math.sin(yaw);
        if (ahead < -1 || Math.abs(aside) > 2.4) return true;
        double way = aside >= 0 ? 1 : -1;
        if (blocked(px + Math.cos(yaw) * way * 1.2, pz - Math.sin(yaw) * way * 1.2)) way = -way;
        if (ahead < 4.5 && decided != at) {
            decided = at;
            if (stamina >= 3 && now >= dashReady) {
                launch(Math.cos(yaw) * way, -Math.sin(yaw) * way);
                return true;
            }
        }
        walkTo(px + Math.cos(yaw) * way * 2, pz - Math.sin(yaw) * way * 2, RUN);
        return true;
    }

    private boolean dash(boolean aside) {
        if (stamina < 3 || now < dashReady) return false;
        double d = Math.max(0.01, distance());
        double ux = (px - bx) / d, uz = (pz - bz) / d;
        launch(aside ? uz : ux, aside ? -ux : uz);
        return true;
    }

    /** Six ticks of it, with eight in which nothing touches. */
    private void launch(double x, double z) {
        stamina -= 3;
        staminaAt = now + 20;
        dashUntil = now + 6;
        safeUntil = now + 8;
        dashReady = now + 15;
        swing = -1;
        drinkLeft = 0;
        dashX = x * 0.72;
        dashZ = z * 0.72;
    }

    /** Off the floor that burns or is about to. */
    private boolean leaveSlag() {
        if (now < jumped + JUMP.length && up() > 0 || !hot(px, pz)) return false;
        double best = 99, x = px, z = pz;
        for (int i = 0; i < 24; i++) {
            for (double far = 0.5; far <= 6; far += 0.5) {
                double a = px + Math.sin(i * Math.PI / 12) * far, c = pz + Math.cos(i * Math.PI / 12) * far;
                if (far < best && ground.holds(a, c, 0.4) && !hot(a, c) && !blocked(a, c)) {
                    best = far;
                    x = a;
                    z = c;
                }
            }
        }
        swing = -1;
        walkTo(x, z, RUN);
        return true;
    }

    private boolean hot(double x, double z) {
        return marks.stream().anyMatch(m -> now - m.born >= Math.min(8, skill.reaction() + 2) && Math.hypot(x - m.x, z - m.z) <= GormRain.RADIUS + 0.15);
    }

    private boolean blocked(double x, double z) { return pillar(x, z, 0.05) >= 0 || !ground.holds(x, z, 0.3); }

    private void walkTo(double x, double z, double speed) {
        double dx = x - px, dz = z - pz, far = Math.hypot(dx, dz);
        if (far < 0.05) return;
        double go = Math.min(speed, far);
        dx = dx / far * go;
        dz = dz / far * go;
        // Nobody walks into the fire with their eyes open, nor into a pillar: around it.
        for (double turn : new double[] {0, 0.5, -0.5, 1, -1, 1.6, -1.6}) {
            double a = dx * Math.cos(turn) - dz * Math.sin(turn), c = dx * Math.sin(turn) + dz * Math.cos(turn);
            boolean burns = skill.dodges() && !hot(px, pz) && hot(px + a * 2, pz + c * 2);
            if (!burns && !blocked(px + a, pz + c)) {
                step(a, c);
                return;
            }
        }
    }

    private void step(double x, double z) {
        if (!blocked(px + x, pz)) px += x;
        if (!blocked(px, pz + z)) pz += z;
    }
}
