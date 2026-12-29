package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.DefenseAward;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Senses;
import dev.doomforge.rival.core.Stance;

/** A body like the player's that does what a {@link Mind} says: {@code Rival} of the game, on a flat floor. */
class Duellist extends Foe {
    /** Between two attacks, at least: {@code Strikes}. */
    static final int PAUSE = 10;
    private static final int BROKEN = 60;

    final Rival rival;
    final Mind mind;
    private final Shove shoved = new Shove();
    private float health;
    private long freeAt;
    private int dodging;
    private double dodgeX;
    private double dodgeZ;
    private int side = 1;

    Duellist(PlayerSim p, Rival rival, Mind mind) {
        super(p);
        this.rival = rival;
        this.mind = mind;
        health = (float) rival.body().health();
    }

    // For whoever has something of its own.

    /** On top of what it sees, before anything else on each tick. */
    void know() {}

    Plan think(Senses s) { return mind.think(p.now, s); }

    /** One of its blows lands. */
    void land(Blow blow) { p.land(blow); }

    /** What it left behind goes on. */
    void leave() {}

    /** The share of a hit that hurts it. */
    float takes() { return 1; }

    /** For how much of a stagger it lets itself be. */
    int reels(int ticks) { return ticks; }

    boolean cornered() { return false; }

    // The body.

    @Override
    double health() { return health; }

    @Override
    void tick() {
        know();
        act();
        leave();
    }

    private void act() {
        if (shoved.moving()) {
            Dir step = shoved.tick();
            p.fx += step.x();
            p.fz += step.z();
        }
        if (p.staggered() || p.cycle.busy()) {
            if (!p.staggered()) advance();
            mind.endure(p.now, senses(), p.staggered());
            return;
        }
        face(30);
        Plan plan = think(senses());
        double d = Math.max(1e-6, p.distance());
        if (plan.dodge() != Plan.Dodge.NONE) {
            double ux = (p.fx - p.x) / d;
            double uz = (p.fz - p.z) / d;
            boolean back = plan.dodge() == Plan.Dodge.BACK;
            dodging = back ? 9 : 5;
            double speed = back ? 0.55 : 0.5;
            side = -side;
            dodgeX = (back ? ux : ux * 0.4 + uz * side * 0.9) * speed;
            dodgeZ = (back ? uz : uz * 0.4 - ux * side * 0.9) * speed;
        }
        if (dodging > 0) {
            dodging--;
            p.fx += dodgeX;
            p.fz += dodgeZ;
            return;
        }
        if (plan.attack() != null && p.now >= freeAt) {
            p.cycle.begin(plan.attack());
            mind.began(plan.attack(), p.now);
            return;
        }
        walk(plan);
    }

    private void walk(Plan plan) {
        double d = Math.max(1e-6, p.distance());
        double ux = (p.x - p.fx) / d;
        double uz = (p.z - p.fz) / d;
        double legs = rival.legs(p.rules.pace());
        double pace = rival.body().speed() / 20 * legs;
        double ahead = switch (plan.feet()) {
            case STAND -> 0;
            case CLOSE_IN -> d > 1.2 ? rival.body().rush() / 20 * legs : 0;
            case CHASE -> RivalBody.CHASE / 20 * legs;
            case BACK_OFF -> -pace;
            case CIRCLE -> d < plan.near() ? -pace : d > plan.far() ? pace : 0;
        };
        double around = plan.feet() == Plan.Feet.CIRCLE && ahead == 0 ? pace * 0.6 : 0;
        if (mind.stance() == Stance.GUARD) {
            ahead *= 0.6;
            around *= 0.6;
        }
        p.fx += ux * ahead + uz * around;
        p.fz += uz * ahead - ux * around;
    }

    private void face(double most) {
        double wanted = Math.atan2(p.z - p.fz, p.x - p.fx);
        double current = Math.atan2(facingZ, facingX);
        double turn = Math.IEEEremainder(wanted - current, 2 * Math.PI);
        current += Math.clamp(turn, -Math.toRadians(most), Math.toRadians(most));
        facingX = Math.cos(current);
        facingZ = Math.sin(current);
    }

    private void advance() {
        StrikeCycle.Event event = p.cycle.tick();
        if (event == StrikeCycle.Event.OVER) {
            end(false);
            return;
        }
        if (!p.cycle.locked()) face(30);
        Blow blow = p.cycle.blow();
        if (p.cycle.stepping()) {
            double near = p.rules.bodies() ? Math.max(touches(), rival.stepsUpTo()) : touches();
            double step = Math.min(p.rules.pace() * blow.advance() / Blow.STEP_TICKS, Math.max(0, p.distance() - near));
            p.fx += facingX * step;
            p.fz += facingZ * step;
        }
        if (event == StrikeCycle.Event.LANDS) land(blow);
    }

    private void end(boolean cut) {
        p.cycle.cut();
        freeAt = p.now + PAUSE;
        mind.ended(cut, p.now);
    }

    @Override
    boolean front() {
        double d = Math.max(1e-6, p.distance());
        return (facingX * (p.x - p.fx) + facingZ * (p.z - p.fz)) / d >= 0.5 - 1e-9;
    }

    private Senses senses() {
        return new Senses(p.distance(), true, front(), p.hands.swing(), p.hands.lands(),
                PlayerSim.REACH + BlowShape.PLAYER_HALF_WIDTH + p.combos.reachBonus(),
                p.drinks(), p.bolts.incoming(), false, cornered(), true);
    }

    // What the player does to it.

    @Override
    Answer answer(Hit hit) {
        Answer answer = mind.answer(hit, p.now);
        if (answer.stagger() > 0) {
            stagger(answer.stagger());
        } else if (answer.cuts() && p.cycle.busy()) {
            end(true);
        }
        return answer;
    }

    /** Left helpless for so long, as far as it lets itself. */
    final void stagger(int asked) {
        int ticks = reels(asked);
        if (ticks <= 0) return;
        if (p.cycle.busy()) end(true);
        p.staggeredUntil = Math.max(p.staggeredUntil, p.now + ticks);
        if (ticks >= BROKEN) p.tally.breaks++;
    }

    @Override
    void hurt(double damage, BlowKind kind) {
        float amount = takes() * (float) damage;
        health -= amount * PlayerSim.share(amount, (float) rival.body().armor(), 0);
    }

    /** It keeps its place unless it is helpless: {@code FoeListeners#onKnockback}. */
    @Override
    void push(double strength) {
        double d = p.distance();
        if (!p.rules.bodies() || !p.staggered() || d < 1e-6) return;
        shoved.by(strength * rival.pushed(), (p.fx - p.x) / d, (p.fz - p.z) / d);
    }

    @Override
    void parried(Blow blow, Parry how) {
        stagger(p.guards.staggerTicks());
        stagger(mind.parried(p.now, how));
    }

    @Override
    void stepped(DefenseAward award) {
        stagger(award.opens());
        stagger(mind.stepped(p.now, award.posture()));
    }

    @Override
    boolean broken() { return mind.stance() == Stance.BROKEN; }

    @Override
    boolean guards() { return mind.stance() == Stance.GUARD || mind.stance() == Stance.AEGIS; }
}
