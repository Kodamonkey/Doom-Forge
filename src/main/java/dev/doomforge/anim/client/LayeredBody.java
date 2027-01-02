package dev.doomforge.anim.client;

import dev.doomforge.anim.BodyClips;
import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.core.Blend;
import dev.doomforge.anim.core.BodyHalf;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.HalfMix;
import dev.doomforge.anim.core.HandsShare;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.sorcery.SpellClips;
import java.util.Objects;
import java.util.Optional;

/**
 * What one player plays with the new core: a clip in the feet and another in the hands, each with its own beginning and end.
 * It says when they come and go; {@link HalfMix} says what is seen of them. Nothing of Minecraft in it.
 */
final class LayeredBody {
    /**
     * How a body is when something in it changes.
     *
     * @param carried    it sits, swims or sleeps: no clip has its legs
     * @param walk       how much it needs its legs for walking, 0 to 1
     * @param leftHanded clips are drawn for the others
     */
    record Bearing(boolean carried, Stance stance, float walk, boolean leftHanded) {
        static final Bearing NONE = new Bearing(false, Stance.NONE, 0, false);
    }

    private final HalfMix mix = new HalfMix();
    private Playing feet;
    private Playing hands;
    /** A loop of the hands, like a spell being held, that a short clip of theirs or a plunge cut into: it goes on after it. */
    private Playing waiting;
    /** What it does under everything else, or null. */
    private String rest;
    /** When it began its last strike. */
    private double struckAt = Double.NEGATIVE_INFINITY;

    /** A clip starts in its half of the body; the other half goes on with its own. */
    void play(String id, Clip clip, int contact, int duration, boolean offHand, Bearing b, double now) {
        Playing next = new Playing(id, new ClipPlayback(clip, now, contact, duration, null), offHand);
        BodyHalf half = BodyClips.half(id);
        if (clip.contactTick() >= 0 && half == BodyHalf.HANDS) {
            struckAt = now;
        }
        if (half == BodyHalf.HANDS) {
            keepLoop(id, clip, now);
            hands = next;
        } else {
            feet = next;
            if (plunging()) {
                giveWay(b, now);
            }
        }
        start(half, next, BodyClips.blend(id), b, now);
    }

    /** The one gesture that needs all of the body. A bolt may be held through it, and is still in the hand on the ground. */
    private boolean plunging() {
        return feet != null && (feet.id().equals(CombatClips.PLUNGE) || feet.id().equals(CombatClips.PLUNGE_LANDING));
    }

    private void giveWay(Bearing b, double now) {
        if (hands == null) {
            return;
        }
        if (hands.clip().clip().loop() && !hands.clip().ending(now)) {
            waiting = hands;
        } else {
            hands.clip().stop(now);
        }
        hands = null;
        mix.stop(BodyHalf.HANDS, now, b.walk);
    }

    private void start(BodyHalf half, Playing next, Blend blend, Bearing b, double now) {
        mix.play(half, next.clip(), b.leftHanded != next.offHand(), blend.ticks(next.clip().clip()), share(b), now, b.walk);
    }

    private void keepLoop(String id, Clip clip, double now) {
        boolean blow = clip.layer() != Layer.FULL && !clip.gesture();
        if (clip.loop() || blow || ends(id, hands) || ends(id, waiting)) {
            waiting = null;
        } else if (hands != null && hands.clip().clip().loop() && !hands.clip().ending(now)) {
            waiting = hands;
        }
    }

    /** Whether this clip is how that loop ends: the spell that was being held leaves the hand. */
    private static boolean ends(String id, Playing loop) {
        return loop != null && SpellClips.releases(id, loop.id());
    }

    /** Whatever plays this clip gives it up. */
    void stop(String id, Bearing b, double now) {
        if (waiting != null && waiting.id().equals(id)) {
            waiting = null;
        }
        if (feet != null && feet.id().equals(id)) {
            feet.clip().stop(now);
            feet = null;
            mix.stop(BodyHalf.FEET, now, b.walk);
        }
        if (hands != null && hands.id().equals(id)) {
            hands.clip().stop(now);
            hands = null;
            mix.stop(BodyHalf.HANDS, now, b.walk);
        }
    }

    /** The same for whatever this half is playing. */
    void stop(BodyHalf half, Bearing b, double now) {
        if (half == BodyHalf.HANDS) {
            waiting = null;
        }
        Playing playing = half == BodyHalf.FEET ? feet : hands;
        if (playing != null) {
            stop(playing.id(), b, now);
        }
    }

    /**
     * How it waits while nothing else plays.
     *
     * @param id a loop, or null to leave it to the game
     */
    void rest(String id, Clip clip, Bearing b, double now) {
        if (!Objects.equals(id, rest)) {
            rest = id;
            mix.rest(clip == null ? null : new ClipPlayback(clip, now, clip.contactTick(), clip.lengthTicks(), null), b.leftHanded, now, b.walk);
        }
    }

    Optional<String> rest() { return Optional.ofNullable(rest); }

    /** Ticks since its last strike began. */
    double sinceStrike(double now) { return now - struckAt; }

    /** Once in every tick. */
    void tick(Bearing b, double now) {
        feet = alive(feet, now);
        hands = alive(hands, now);
        if (hands == null && waiting != null && !plunging()) {
            hands = new Playing(waiting.id(), waiting.clip().resumed(now, null, false), waiting.offHand());
            waiting = null;
            start(BodyHalf.HANDS, hands, Blend.STANCE, b, now); // The arm comes from wherever the body has thrown it.
        }
        mix.tick(share(b), now, b.walk);
    }

    private static Playing alive(Playing playing, double now) {
        return playing == null || playing.clip().ending(now) ? null : playing;
    }

    private HandsShare share(Bearing b) {
        if (b.carried) {
            return HandsShare.CARRIED;
        }
        if (feet != null) {
            if (MobilityClips.isDash(feet.id())) return HandsShare.DASH;
            if (MobilityClips.isRoll(feet.id())) return HandsShare.ROLL;
            if (MobilityClips.isSlide(feet.id())) return HandsShare.SLIDE;
            if (feet.id().equals(MobilityClips.GLIDE)) return HandsShare.GLIDE;
        }
        return HandsShare.of(b.stance);
    }

    boolean handsFree() { return hands == null && waiting == null; }

    HalfMix mix() { return mix; }

    Optional<Playing> feet() { return Optional.ofNullable(feet); }

    /** What is told of a body that can only say one thing: the blow or the spell before the step under it. */
    Optional<Playing> foremost() { return Optional.ofNullable(hands != null ? hands : feet); }

    Optional<Playing> waiting() { return Optional.ofNullable(waiting); }

    /** The spell in its hand, also while a shorter one is made. */
    Optional<Playing> gesture() {
        return Optional.ofNullable(hands).filter(LayeredBody::isGesture)
                .or(() -> Optional.ofNullable(waiting).filter(LayeredBody::isGesture));
    }

    private static boolean isGesture(Playing playing) { return playing.clip().clip().gesture(); }

    /**
     * What moves the weapon in the player's own view. A spell is made by its own hand and leaves the weapon to a guard that
     * waits behind it, or else to the feet. A plunge has it for itself until a blow begins, maybe before all of the landing
     * has been seen.
     */
    Optional<Playing> weapon() {
        if (!mix.curled()) {
            for (Playing playing : new Playing[] {hands, plunging() ? null : waiting}) {
                if (playing != null && !playing.offHand() && !isGesture(playing)) {
                    return Optional.of(playing);
                }
            }
        }
        return feet();
    }

    /** Nothing plays, nothing waits, and nothing is left to see. */
    boolean over(double now) { return waiting == null && mix.still(now); }
}
