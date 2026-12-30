package dev.doomforge.combat.core.sim;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.ArcanistMind;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.Stance;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Whoever fights with bolts and a push: the arcanist, and Ysra on top of it. */
class CasterFoe extends Duellist {
    /** From the middle of a bolt to that of whoever it touches. */
    private static final double TOUCHES = 0.6;
    private static final int FLIES = 40;
    /** Further than this, keeping moving is enough for a bolt. */
    private static final double WEAVES_FROM = 5;
    private static final double PUSHED_FROM = 5.5;

    private static final class Missile {
        final Blow blow;
        double x;
        double z;
        final double vx;
        final double vz;
        int left = FLIES;

        Missile(Blow blow, double x, double z, double vx, double vz) {
            this.blow = blow;
            this.x = x;
            this.z = z;
            this.vx = vx;
            this.vz = vz;
        }
    }

    final ArcanistMind mind;
    private final List<Missile> missiles = new ArrayList<>();

    CasterFoe(PlayerSim p, Rival rival, ArcanistMind mind) {
        super(p, rival, mind);
        this.mind = mind;
    }

    @Override
    void land(Blow blow) {
        ArcanistTuning t = mind.tuning();
        switch (blow.id()) {
            case ArcanistBlows.BOLT -> cast(blow.damage(t.bolts().damage()), 0);
            case ArcanistBlows.CHARGED -> cast(blow.damage(t.bolts().chargedDamage()), 0);
            case ArcanistBlows.REPULSION -> {
                ArcanistTuning.Repulsion r = t.repulsion();
                if (p.distance() <= r.radius() && p.harm(blow.damage(r.damage()))) p.fling(r.push());
                mind.pushed(p.now);
            }
            default -> super.land(blow);
        }
    }

    /** @param turn degrees away from the player */
    final void cast(Blow blow, double turn) {
        double d = Math.max(1e-6, p.distance());
        double speed = mind.tuning().bolts().speed();
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        double c = Math.cos(Math.toRadians(turn));
        double s = Math.sin(Math.toRadians(turn));
        missiles.add(new Missile(blow, p.fx, p.fz, (ux * c - uz * s) * speed, (ux * s + uz * c) * speed));
    }

    @Override
    void leave() {
        for (Iterator<Missile> it = missiles.iterator(); it.hasNext();) {
            Missile b = it.next();
            double t = Math.clamp(((p.x - b.x) * b.vx + (p.z - b.z) * b.vz) / (b.vx * b.vx + b.vz * b.vz), 0, 1);
            boolean touches = Math.hypot(p.x - b.x - b.vx * t, p.z - b.z - b.vz * t) < TOUCHES;
            if (touches && !p.hands.protectedNow()) {
                p.harm(b.blow);
                it.remove();
                continue;
            }
            b.x += b.vx;
            b.z += b.vz;
            if (--b.left <= 0) it.remove();
        }
    }

    @Override
    boolean casts() { return true; }

    @Override
    boolean exposed() { return mind.stance() != Stance.AEGIS && mind.stance() != Stance.STEP; }

    @Override
    double safeFrom(Blow blow) {
        if (blow.id().equals(ArcanistBlows.REPULSION)) return PUSHED_FROM;
        return blow.power() == BlowPower.MAGIC ? WEAVES_FROM : super.safeFrom(blow);
    }

    @Override
    boolean throwsWith(Blow blow) { return blow.power() == BlowPower.MAGIC && !blow.id().equals(ArcanistBlows.REPULSION); }

    @Override
    int flying() { return missiles.size(); }

    @Override
    boolean arrivesWithin(int ticks) {
        for (Missile b : missiles) {
            boolean towards = (p.x - b.x) * b.vx + (p.z - b.z) * b.vz > 0;
            if (towards && Math.hypot(p.x - b.x, p.z - b.z) <= Math.hypot(b.vx, b.vz) * ticks + TOUCHES) return true;
        }
        return false;
    }
}
