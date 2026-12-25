package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;

/**
 * How Ysra fights: as an arcanist who goes from pillar to pillar instead of leaping away, and who puts out the light
 * once she is badly hurt.
 */
public final class YsraMind extends ArcanistMind {
    private static final String FAN = "fan";
    /** She does not go away from somebody who is further than this, unless it has been long. */
    private static final double CHASED = 7;
    private static final int PROVOKED_TICKS = 100;

    private final YsraTuning numbers;
    private float health = 1;
    private boolean dark;
    /** She is putting out the light: nothing takes that from her hands, though it hurts her whole. */
    private boolean darkening;
    private boolean waits;
    private boolean ways = true;
    private long blinkAt;
    /** Until when she remembers that whoever is down there still strikes her. */
    private long provokedUntil;

    public YsraMind(YsraTuning numbers, Chance chance, long now) {
        super(numbers.arcanist(), chance, now);
        this.numbers = numbers;
        blinkAt = now + numbers.blink().everyMin();
        YsraTuning.Fan f = numbers.fan();
        learn(new Trick(FAN, YsraBlows.fan(numbers), 3, 18, f.everyMin(), f.everyMax()), now);
    }

    public YsraTuning numbers() { return numbers; }

    /**
     * What she knows on top of what she sees, told before each thought.
     *
     * @param health from 0 to 1
     * @param waits  whoever she fights has fallen where she does not go
     * @param ways   there is another pillar to go to
     */
    public void told(float health, boolean waits, boolean ways) {
        this.health = health;
        this.waits = waits;
        this.ways = ways;
    }

    /** She has come out at another pillar: whoever runs straight at her gets a bolt in the face. */
    public void arrived(long now) { pushed(now); }

    public boolean dark() { return dark; }

    /** The light goes out, or it was out when she was saved. */
    public void darken() {
        dark = true;
        darkening = false;
    }

    /** While she puts it out she reels from nothing. */
    public int reels(int ticks) { return darkening ? 0 : ticks; }

    /** The share of a hit that hurts her. {@code open}: casting, or staggered. */
    public float takes(boolean open) { return open ? 1 : numbers.veil(); }

    @Override
    public void rest(long now) {
        super.rest(now);
        dark = false;
        darkening = false;
        waits = false;
        provokedUntil = 0;
        blinkAt = now + numbers.blink().everyMin();
    }

    @Override
    protected Plan decide(long now, Senses s) {
        if (waits && !(s.sees() && now < provokedUntil)) return Plan.walk(Plan.Feet.STAND, 0, 0);
        if (!dark && health <= numbers.dark().from() && !s.shielded() && s.sees() && s.clear()) {
            return Plan.walk(Plan.Feet.STAND, 0, 0).strike(YsraBlows.dark(numbers));
        }
        if (stance() == Stance.FADING) return Plan.walk(Plan.Feet.STAND, 0, 0);
        // With somewhere else to go she is never cornered: the edge behind her does not hold her there.
        Plan plan = super.decide(now, ways ? s.uncornered() : s);
        // What another arcanist does with a leap she does by going somewhere else.
        boolean flees = plan.dodge() == Plan.Dodge.BACK;
        if (s.shielded() || !ways) return plan;
        boolean chased = s.distance() < CHASED || s.cornered();
        if (flees || now >= blinkAt && chased && stance() == Stance.FREE) {
            blinkAt = now + chance.between(numbers.blink().everyMin(), numbers.blink().everyMax());
            take(Stance.FADING, now, numbers.blink().ticks());
            return Plan.walk(Plan.Feet.STAND, 0, 0);
        }
        return plan;
    }

    @Override
    public void began(Attack attack, long now) {
        super.began(attack, now);
        darkening = attack.blows().getFirst().id().equals(YsraBlows.DARK);
    }

    @Override
    public void ended(boolean cut, long now) {
        super.ended(cut, now);
        darkening = false;
    }

    @Override
    public Answer answer(Hit hit, long now) {
        provokedUntil = now + PROVOKED_TICKS;
        if (darkening) return Answer.LANDS;
        return stance() == Stance.FADING ? Answer.DODGED : super.answer(hit, now);
    }
}
