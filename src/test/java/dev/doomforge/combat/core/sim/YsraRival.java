package dev.doomforge.combat.core.sim;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Pillars;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Senses;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.rival.core.YsraBlows;
import dev.doomforge.rival.core.YsraMind;
import dev.doomforge.rival.core.YsraTuning;
import java.util.List;

/** Ysra, on a tower with its five pillars. Her numbers are the same with the new core. */
public record YsraRival(YsraTuning tuning) implements Rival {
    private static final Pillars.Place CENTRE = new Pillars.Place(0, 5);
    private static final double TOWER = 11.5;
    /** This near the edge there is no way back. */
    private static final double EDGE = 1.4;

    public static YsraRival defaults() { return new YsraRival(YsraTuning.defaults()); }

    @Override
    public Mind mind(Chance chance, long now) { return new YsraMind(tuning, chance, now); }

    @Override
    public RivalBody body() { return tuning.arcanist().body(); }

    /** {@link Rules#DUEL} knew her without it. */
    @Override
    public double legs(double pace) { return pace == 1 ? 1 : pace * YsraTuning.LIGHTNESS; }

    @Override
    public double away() { return 9; }

    @Override
    public Foe enter(PlayerSim p) { return new Body(p, this, new YsraMind(tuning, p::luck, p.now)); }

    private static double out(double x, double z) { return Math.hypot(x - CENTRE.x(), z - CENTRE.z()); }

    private static final class Body extends CasterFoe {
        private final YsraMind mind;
        private final YsraTuning t;
        private Pillars.Place goingTo;

        Body(PlayerSim p, YsraRival rival, YsraMind mind) {
            super(p, rival, mind);
            this.mind = mind;
            t = rival.tuning();
        }

        @Override
        void know() {
            mind.told((float) health() / (float) rival.body().health(), false, true);
            double out = out(p.fx, p.fz);
            if (out > TOWER) { // She does not walk off her tower.
                p.fx = CENTRE.x() + (p.fx - CENTRE.x()) * TOWER / out;
                p.fz = CENTRE.z() + (p.fz - CENTRE.z()) * TOWER / out;
            }
        }

        @Override
        Plan think(Senses s) {
            boolean fading = mind.stance() == Stance.FADING;
            Plan plan = super.think(s);
            if (!fading && mind.stance() == Stance.FADING) {
                goingTo = Pillars.next(Pillars.without(CENTRE), new Pillars.Place(p.fx, p.fz),
                        List.of(new Pillars.Place(p.x, p.z)), t.blink().clear(), p::luck);
            }
            if (fading && mind.stance() != Stance.FADING) arrive();
            return plan;
        }

        private void arrive() {
            if (goingTo == null) return;
            if (Math.hypot(goingTo.x() - p.x, goingTo.z() - p.z) < t.blink().taken()) {
                stagger(t.blink().lost());
                return;
            }
            p.fx = goingTo.x();
            p.fz = goingTo.z();
            p.tally.special++;
            mind.arrived(p.now);
        }

        @Override
        void land(Blow blow) {
            switch (blow.id()) {
                case YsraBlows.FAN -> {
                    for (int i = -1; i <= 1; i++) cast(blow.damage(t.fan().damage()), i * t.fan().turn());
                }
                case YsraBlows.DARK -> mind.darken();
                default -> super.land(blow);
            }
        }

        /** Putting out the light does nothing to anybody. */
        @Override
        boolean harms(Blow blow) { return !blow.id().equals(YsraBlows.DARK); }

        @Override
        float takes() { return mind.takes(p.cycle.busy() || p.staggered()); }

        @Override
        int reels(int ticks) { return mind.reels(ticks); }

        @Override
        boolean cornered() {
            double d = Math.max(1e-6, p.distance());
            return out(p.fx, p.fz) > TOWER - EDGE
                    && out(p.fx + (p.fx - p.x) / d, p.fz + (p.fz - p.z) / d) > TOWER;
        }
    }
}
