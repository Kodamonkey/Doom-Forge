package dev.doomforge.combat.core.sim;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.OrenBlows;
import dev.doomforge.rival.core.OrenMind;
import dev.doomforge.rival.core.OrenTuning;
import dev.doomforge.rival.core.RivalBody;

/** Oren, the sworn knight. */
public record OrenRival(OrenTuning tuning) implements Rival {
    /** Out of the reach of the oath, with room to spare. */
    private static final double OUT = 5.4;
    /** Ticks after the sword goes in during which one had better not be there. */
    private static final int SHAKES = 11;

    public static OrenRival defaults() { return new OrenRival(OrenTuning.defaults()); }

    /** The same numbers, but the second of his slashes passes over whoever rolls. */
    public static OrenRival newCore() { return new OrenRival(OrenTuning.defaults().withHighSweep()); }

    @Override
    public Mind mind(Chance chance, long now) { return new OrenMind(tuning, chance, now); }

    @Override
    public RivalBody body() { return tuning.knight().body(); }

    @Override
    public double away() { return 6; }

    @Override
    public double pushed() { return 0.2; }

    @Override
    public Foe enter(PlayerSim p) { return new Body(p, this, new OrenMind(tuning, p::luck, p.now)); }

    private static final class Body extends Duellist {
        private final OrenMind mind;
        private final OrenTuning t;
        private final WaveRing ring;
        /** The shock of the oath began on this tick, and there. */
        private long shockAt = -1;
        private double shockX;
        private double shockZ;

        Body(PlayerSim p, OrenRival rival, OrenMind mind) {
            super(p, rival, mind);
            this.mind = mind;
            t = rival.tuning();
            ring = new WaveRing(t.oath().reach(), t.oath().speed());
        }

        @Override
        void know() { mind.told((float) health() / (float) rival.body().health(), p.hands.down()); }

        @Override
        void land(Blow blow) {
            if (!blow.id().equals(OrenBlows.OATH)) {
                super.land(blow);
                return;
            }
            mind.swear(p.now);
            p.tally.special++;
            shockAt = p.now;
            shockX = p.fx;
            shockZ = p.fz;
        }

        /** It runs along the floor: left behind, crossed with a dash or under the feet of whoever is in the air. */
        @Override
        void leave() {
            if (shockAt < 0) return;
            int tick = (int) (p.now - shockAt) + 1;
            if (ring.over(tick)) {
                shockAt = -1;
            } else if (ring.touches(tick, Math.hypot(p.x - shockX, p.z - shockZ), BlowShape.PLAYER_HALF_WIDTH, p.hands.up())
                    && !p.hands.protectedNow()) {
                p.harm(OrenBlows.shock(t));
                shockAt = -1;
            }
        }

        @Override
        float takes() { return mind.takes(p.now); }

        @Override
        int reels(int ticks) { return mind.reels(ticks, p.now); }

        @Override
        float guardTimes() { return mind.sworn(p.now) ? t.oath().guardTimes() : 1; }

        @Override
        double burstsWithin() {
            Blow blow = p.blow();
            return blow != null && blow.id().equals(OrenBlows.OATH) && p.cycle.elapsed() < blow.windup() + SHAKES ? OUT : 0;
        }
    }
}
