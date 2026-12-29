package dev.doomforge.anim.core;

import java.util.Optional;

/**
 * A body whose feet play one clip and whose hands play another. The feet have the hips and the legs, the hands the torso
 * and the arms, and {@link HandsShare} says how much one gives way to the other. Whatever changes, no part jumps, neither
 * in place nor in speed: {@link Seam}.
 *
 * <p>Times are ticks plus the partial tick, as in {@link ClipPlayback}. Everything that changes it is told in order; it can
 * be asked for any moment from the last change on. {@code walk} is how much the legs are needed for walking, from 0 to 1.
 * It only draws: no rule may read it.
 */
public final class HalfMix {
    /** Part of the turn of the hips that the torso takes over when the legs do not follow a strike. */
    private static final float HIPS_IN_TORSO = 0.5f;
    /** To tell how fast something begins to go, in ticks. */
    private static final float SOON = 0.02f;

    /** @param mirror the clip is seen in a mirror: the other hand makes it, or the player is left-handed */
    private record Playing(ClipPlayback clip, boolean mirror, float ticks) {
        Seen at(Part part, double now) {
            Seen s = clip.plain(mirror ? part.mirror() : part, now);
            return mirror ? s.mirrored() : s;
        }

        /** The arm that does not make the gesture, or that has no weapon. */
        boolean free(Part part) {
            return switch (mirror ? part.mirror() : part) {
                case LEFT_ARM, LEFT_FOREARM, LEFT_ITEM -> !clip.clip().twoHanded();
                default -> false;
            };
        }

        /** Of the legs, for a clip on its own. */
        float legs(double now, float walk) {
            float keeps = clip.keepsLegs(now);
            return keeps + (1 - keeps) * Layer.UPPER.legWeight(walk);
        }
    }

    /** @param curled the hands are inside a roll: what they do does not show yet */
    private record State(Playing feet, Playing hands, HandsShare share, boolean curled) {}

    private final Seams<Part> seams = new Seams<>(Part.class);
    private State state = new State(null, null, HandsShare.GROUND, false);
    /** A turn of the body goes on that was past its half: on the way it lies on the ground. */
    private Seam lying;
    private float loweredAtFirst;
    private float loweringAtFirst;

    /**
     * A clip starts, in place of the one that this half was playing.
     *
     * @param clip  made with nothing before it. A strike is over its blend half a tick before its contact, whatever this says
     * @param ticks how long it takes to take over: {@link Blend}
     */
    public void play(BodyHalf half, ClipPlayback clip, boolean mirror, float ticks, double now, float walk) {
        Playing playing = new Playing(clip, mirror, ticks);
        change(half == BodyHalf.FEET ? with(playing, state.hands, state.share, now)
                : with(state.feet, playing, state.share, now), ticks, now, walk);
    }

    /** This half has nothing more to play. */
    public void stop(BodyHalf half, double now, float walk) {
        State next = half == BodyHalf.FEET ? with(null, state.hands, state.share, now) : with(state.feet, null, state.share, now);
        change(next, resting(next), now, walk);
    }

    /** The feet hold the body in another way. */
    public void stand(HandsShare share, double now, float walk) {
        if (share != state.share) change(with(state.feet, state.hands, share, now), Blend.STANCE.ticks(), now, walk);
    }

    /** Once in every tick, before anything else in it: lets go of what is over, and takes the arms out of a roll. */
    public void tick(double now, float walk) {
        Playing feet = state.feet != null && state.feet.clip.ending(now) ? null : state.feet;
        Playing hands = state.hands != null && state.hands.clip.ending(now) ? null : state.hands;
        State next = with(feet, hands, state.share, now);
        if (feet != state.feet || hands != state.hands) {
            change(next, resting(next), now, walk);
        } else if (next.curled != state.curled) {
            change(next, hands.ticks, now, walk);
        }
    }

    /**
     * An impact now: what the hands do, or the feet if they do nothing, all but stops for so many ticks and then catches up.
     * Not before the contact of a strike, which nothing may delay.
     */
    public void hold(double now, float ticks) {
        Playing held = state.hands != null ? state.hands : state.feet;
        if (held != null && !held.clip.warning(now)) held.clip.hold(now, ticks);
    }

    /** What the clips do to a part, in the body as it is seen. */
    public Seen of(Part part, double now, float walk) { return seen(state, part, now, walk); }

    public Optional<ClipPlayback> playing(BodyHalf half) {
        return Optional.ofNullable(half == BodyHalf.FEET ? state.feet : state.hands).map(Playing::clip);
    }

    public HandsShare share() { return state.share; }

    /** Nothing plays, and nothing of what did is left. */
    public boolean still(double now) { return state.feet == null && state.hands == null && seams.over(now); }

    private static State with(Playing feet, Playing hands, HandsShare share, double now) {
        boolean strike = hands != null && hands.clip.clip().contactTick() >= 0;
        return new State(feet, hands, share, feet != null && hands != null && !share.opens(feet.clip.elapsedTicks(now), strike));
    }

    private static float resting(State next) {
        return next.feet == null ? Blend.REST.ticks() : Blend.STANCE.ticks();
    }

    private void change(State next, float ticks, double now, float walk) {
        State old = state;
        float time = ticks;
        if (next.hands != null) {
            // Too near the contact there is no time left to change without a jump: the blow itself is all in the arms.
            float left = next.hands.clip.untilContact(now) - Blend.BEFORE_CONTACT;
            if (left >= 1) time = Math.min(time, left);
        }
        seams.change(now, time, (part, t) -> seen(old, part, t, walk), (part, t) -> plain(old, part, t, walk),
                (part, t) -> plain(next, part, t, walk));
        state = next;
        Seam turn = seams.get(Part.ROOT, now);
        if (turn != null && turn.start() == now) {
            lying = Math.abs(turn.gap().rotX()) > ClipPlayback.OVER ? turn : null;
            loweredAtFirst = lower(now, walk);
            loweringAtFirst = (lower(now + SOON, walk) - loweredAtFirst) / SOON;
        }
    }

    private float lower(double now, float walk) {
        return ClipPlayback.lower(seams.on(Part.ROOT, plain(state, Part.ROOT, now, walk), now).add().rotX());
    }

    private Seen seen(State s, Part part, double now, float walk) {
        Seen seen = seams.on(part, plain(s, part, now, walk), now);
        if (part != Part.ROOT || lying == null || lying.over(now)) return seen;
        float lower = ClipPlayback.lower(seen.add().rotX())
                - lying.left(loweredAtFirst, loweringAtFirst, Seam.PIXELS, (float) Math.max(0, now - lying.start()));
        return new Seen(null, seen.add().plus(new PartPose(0, 0, 0, 0, lower, 0), 1), seen.share());
    }

    private static Seen plain(State s, Part part, double now, float walk) {
        boolean legsToo = s.share != HandsShare.CARRIED;
        float feetLegs = s.feet == null || !legsToo ? 0 : s.feet.legs(now, walk);
        Playing hands = s.curled ? null : s.hands;
        float handsLegs = hands == null || !s.share.legs() ? 0 : handsLegs(hands, feetLegs, now, walk);
        Seen none = Seen.nothing(part.defaultMode());
        Seen feet = s.feet == null ? none : s.feet.at(part, now);
        if (BodyHalf.of(part) == BodyHalf.FEET) {
            Seen below = none.under(feet, feetLegs);
            return hands == null ? below : below.under(hands.at(part, now), handsLegs);
        }
        if (part == Part.HEAD) {
            // It goes round with the hips, and not when they stay.
            Seen below = none.under(feet, feetLegs);
            return hands == null ? below : below.under(hands.at(part, now), hands.clip.clip().gesture() ? 1 : handsLegs);
        }
        if (hands == null || hands.free(part) && s.feet != null && !s.share.freeArm()) return feet;
        Seen top = hands.at(part, now);
        if (part != Part.BODY) return top;
        float turned = HIPS_IN_TORSO * (1 - handsLegs) * around(hands.at(Part.ROOT, now).add().rotY());
        return feet.under(new Seen(null, top.add().plus(new PartPose(0, turned, 0, 0, 0, 0), 1), top.share()), s.share.torso());
    }

    /** A strike of the whole body takes the legs; any other only has them while neither walking nor the feet need them. */
    private static float handsLegs(Playing hands, float feetLegs, double now, float walk) {
        float keeps = hands.clip.keepsLegs(now);
        return keeps + (1 - keeps) * (1 - feetLegs) * Layer.UPPER.legWeight(walk);
    }

    /** A turn of the hips as the torso can follow it: the same while it is small, and nothing after going right round. */
    private static float around(float degrees) { return (float) Math.toDegrees(Math.sin(Math.toRadians(degrees))); }
}
