package dev.doomforge.anim.core;

import java.util.Optional;

/**
 * A body whose feet play one clip and whose hands play another. The feet have the hips and the legs, the hands the torso
 * and the arms, and {@link HandsShare} says how much one gives way to the other. Whatever changes, no part jumps, neither
 * in place nor in speed: {@link Seam}.
 *
 * <p>Times are ticks plus the partial tick, as in {@link ClipPlayback}. Everything that changes it is told in order; it can
 * be asked for any moment from {@link #since} on. {@code walk} is how much the legs are needed for walking, from 0 to 1.
 * It only draws: no rule may read it.
 */
public final class HalfMix {
    /** Part of the turn of the hips that the torso takes over when the legs do not follow a strike. */
    private static final float HIPS_IN_TORSO = 0.5f;
    /** Further down than this, in pixels, or leaning more than this, in degrees, a body takes its time to get up. */
    private static final float DOWN = 3;
    private static final float LEANING = 30;
    /** What is left of the weapon's arm at rest, and of the other one, when the body walks: the walk swings them. */
    private static final float ARMED = 0.5f;
    private static final float FREE = 0.1f;
    /** To tell how fast something begins to go, in ticks. */
    private static final float SOON = 0.02f;

    /** @param mirror the clip is seen in a mirror: the other hand makes it, or the player is left-handed */
    private record Playing(ClipPlayback clip, boolean mirror, float ticks) {
        boolean has(Part part) { return clip.clip().parts().containsKey(mirror ? part.mirror() : part); }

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

    /**
     * @param rest   what the body does under both, when they leave it anything
     * @param curled the hands are inside a roll: what they do does not show yet
     */
    private record State(Playing feet, Playing hands, Playing rest, HandsShare share, boolean curled) {
        /** The fist that the feet keep on something. */
        boolean keeps(Part part) {
            return share.holds() && feet != null && feet.has(part) && (part == Part.LEFT_ARM || part == Part.LEFT_FOREARM
                    || part == Part.RIGHT_ARM || part == Part.RIGHT_FOREARM);
        }
    }

    /** All that is drawn between two changes. */
    private record Drawn(State state, Seams<Part> seams, Seam lying, float loweredAtFirst, float loweringAtFirst) {}

    private final Past<Drawn> past = new Past<>();
    private final Seams<Part> seams = new Seams<>(Part.class);
    private State state = new State(null, null, null, HandsShare.GROUND, false);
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
        play(half, clip, mirror, ticks, state.share, now, walk);
    }

    /** The same when the feet hold the body in another way from now on because of it: a dash, a roll, a glide. */
    public void play(BodyHalf half, ClipPlayback clip, boolean mirror, float ticks, HandsShare share, double now, float walk) {
        Playing playing = new Playing(clip, mirror, ticks);
        change(half == BodyHalf.FEET ? with(playing, state.hands, share, now) : with(state.feet, playing, share, now), ticks, now, walk);
    }

    /** This half has nothing more to play: it is let go, or something has cut it. */
    public void stop(BodyHalf half, double now, float walk) {
        State next = half == BodyHalf.FEET ? with(null, state.hands, state.share, now) : with(state.feet, null, state.share, now);
        Playing stopped = half == BodyHalf.FEET ? state.feet : state.hands;
        // What was going round in a roll takes its time all the same.
        boolean cut = stopped != null && !stopped.clip.clip().loop() && (half == BodyHalf.HANDS || state.share != HandsShare.ROLL);
        change(next, cut ? Blend.CUT.ticks() : resting(next), now, walk);
    }

    /**
     * What the body does from now on when nothing else plays: a loop, or null to leave it to the game. It is nobody's gesture,
     * and it is not in {@link #playing}.
     */
    public void rest(ClipPlayback clip, boolean mirror, double now, float walk) {
        State next = new State(state.feet, state.hands, clip == null ? null : new Playing(clip, mirror, Blend.REST.ticks()), state.share, state.curled);
        change(next, clip == null ? Blend.CUT.ticks() : Blend.REST.ticks(), now, walk);
    }

    /** The feet hold the body in another way. */
    public void stand(HandsShare share, double now, float walk) {
        if (share != state.share) change(with(state.feet, state.hands, share, now), Blend.STANCE.ticks(), now, walk);
    }

    /** Once in every tick: lets go of what is over, and takes the arms out of a roll. */
    public void tick(double now, float walk) { tick(state.share, now, walk); }

    /** The same with how the feet hold the body now, as in {@link #stand}. */
    public void tick(HandsShare share, double now, float walk) {
        Playing feet = state.feet != null && state.feet.clip.ending(now) ? null : state.feet;
        Playing hands = state.hands != null && state.hands.clip.ending(now) ? null : state.hands;
        State next = with(feet, hands, share, now);
        if (feet != state.feet || hands != state.hands) {
            change(next, resting(next), now, walk);
        } else if (share != state.share) {
            change(next, Blend.STANCE.ticks(), now, walk);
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
    public Seen of(Part part, double now, float walk) {
        Drawn before = now < seams.changed() ? past.at(now) : null;
        return seen(before == null ? drawn(state) : before, part, now, walk);
    }

    public Optional<ClipPlayback> playing(BodyHalf half) {
        return Optional.ofNullable(half == BodyHalf.FEET ? state.feet : state.hands).map(Playing::clip);
    }

    public HandsShare share() { return state.share; }

    /** The hands are inside a roll, and what they do does not show yet. */
    public boolean curled() { return state.curled; }

    /** No earlier moment can be asked for. */
    public double since() { return past.since(seams.changed()); }

    /** Nothing plays, and nothing of what did is left. */
    public boolean still(double now) { return state.feet == null && state.hands == null && state.rest == null && seams.over(now); }

    private State with(Playing feet, Playing hands, HandsShare share, double now) {
        return new State(feet, hands, state.rest, share,
                feet != null && hands != null && !share.opens(feet.clip.elapsedTicks(now), hands.clip.clip()));
    }

    private static float resting(State next) {
        return next.feet == null ? Blend.REST.ticks() : Blend.STANCE.ticks();
    }

    private void change(State next, float ticks, double now, float walk) {
        State old = state;
        past.add(new Drawn(old, seams.copy(), lying, loweredAtFirst, loweringAtFirst), seams.changed(), now);
        // Too near the contact there is no time left to change without a jump: the blow itself is all in the arms.
        float left = next.hands == null ? 0 : next.hands.clip.untilContact(now) - Blend.BEFORE_CONTACT;
        float arms = left >= 1 ? Math.min(ticks, left) : ticks;
        // From lying to upright in what is left of a blow would be a jump, and the blow does not need it.
        boolean rises = old.share == HandsShare.GLIDE || next.share == HandsShare.GLIDE || getsUp(old, next, now, walk);
        seams.change(now, part -> rises && BodyHalf.of(part) == BodyHalf.FEET ? Math.max(arms, Blend.STANCE.ticks()) : arms, (part, t) -> seen(drawn(old), part, t, walk), (part, t) -> plain(old, part, t, walk),
                (part, t) -> plain(next, part, t, walk));
        state = next;
        Seam turn = seams.get(Part.ROOT, now);
        if (turn != null && turn.start() == now) {
            lying = Math.abs(turn.gap().rotX()) > ClipPlayback.OVER ? turn : null;
            loweredAtFirst = lower(now, walk);
            loweringAtFirst = (lower(now + SOON, walk) - loweredAtFirst) / SOON;
        }
    }

    /** Something other than the feet takes them out of where they were down. A roll is round by then, and its strike goes on with it. */
    private boolean getsUp(State old, State next, double now, float walk) {
        boolean theirs = next.feet != null && next.feet != old.feet;
        if (theirs || old.share == HandsShare.ROLL || next.share == HandsShare.ROLL) return false;
        PartPose gap = seen(drawn(old), Part.ROOT, now, walk).add().plus(plain(next, Part.ROOT, now, walk).add(), -1).unwound();
        return gap.offY() > DOWN || Math.abs(gap.rotX()) > LEANING;
    }

    private float lower(double now, float walk) {
        return ClipPlayback.lower(seams.on(Part.ROOT, plain(state, Part.ROOT, now, walk), now).add().rotX());
    }

    private Drawn drawn(State s) { return new Drawn(s, seams, lying, loweredAtFirst, loweringAtFirst); }

    private static Seen seen(Drawn d, Part part, double now, float walk) {
        Seen seen = d.seams.on(part, plain(d.state, part, now, walk), now);
        if (part != Part.ROOT || d.lying == null || d.lying.over(now)) return seen;
        float lower = ClipPlayback.lower(seen.add().rotX())
                - d.lying.left(d.loweredAtFirst, d.loweringAtFirst, Seam.PIXELS, (float) Math.max(0, now - d.lying.start()));
        return new Seen(null, seen.add().plus(new PartPose(0, 0, 0, 0, lower, 0), 1), seen.share());
    }

    private static Seen plain(State s, Part part, double now, float walk) {
        boolean legsToo = s.share != HandsShare.CARRIED;
        float feetLegs = s.feet == null || !legsToo ? 0 : s.feet.legs(now, walk);
        Playing hands = s.curled ? null : s.hands;
        float feetKeep = s.feet == null ? 0 : s.feet.clip.keepsLegs(now);
        float handsLegs = hands == null || !s.share.legs() ? 0 : handsLegs(hands, s.feet, feetKeep, now, walk);
        Seen none = atRest(s, part, now, walk);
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
        if (hands == null) return feet;
        if (s.rest != null && !hands.has(part)) return feet;
        Seen top = hands.at(part, now);
        // A dash that has pushed gives the other arm back little by little: it would wave alone while the strike goes on.
        if (hands.free(part) && s.feet != null && !s.share.freeArm()) {
            return (s.keeps(part) ? held(s, part, now, walk) : feet).under(top, 1 - feetKeep);
        }
        if (part != Part.BODY) return top;
        PartPose hips = hands.at(Part.ROOT, now).add();
        PartPose turned = new PartPose(around(hips.rotX()), around(hips.rotY()), around(hips.rotZ()), 0, 0, 0);
        return feet.under(new Seen(null, top.add().plus(turned, HIPS_IN_TORSO * (1 - handsLegs)), top.share()), s.share.torso());
    }

    /** What is under whatever plays: the body at rest, as far as walking leaves it be. */
    private static Seen atRest(State s, Part part, double now, float walk) {
        Seen nothing = Seen.nothing(part.defaultMode());
        if (s.rest == null || !s.rest.has(part)) return nothing;
        float still = Layer.UPPER.legWeight(walk);
        float over = BodyHalf.of(part) == BodyHalf.FEET || part == Part.BODY || part == Part.HEAD ? still
                : still + (1 - still) * (s.rest.free(part) ? FREE : ARMED);
        return nothing.under(s.rest.at(part, now), over);
    }

    /** The arm of a hand that holds on, which stays there although the torso goes with the strike. */
    private static Seen held(State s, Part part, double now, float walk) {
        boolean left = part == Part.LEFT_ARM || part == Part.LEFT_FOREARM;
        Seen upper = s.feet.at(left ? Part.LEFT_ARM : Part.RIGHT_ARM, now);
        Seen fore = s.feet.at(left ? Part.LEFT_FOREARM : Part.RIGHT_FOREARM, now);
        Arm arm = new Arm(upper.set(), fore.set(), left ? 1 : -1)
                .keeping(s.feet.at(Part.BODY, now).add(), plain(s, Part.BODY, now, walk).add());
        boolean isUpper = part == Part.LEFT_ARM || part == Part.RIGHT_ARM;
        return new Seen(isUpper ? arm.upper() : arm.fore(), (isUpper ? upper : fore).add(), 1);
    }

    /**
     * A strike of the whole body takes the legs; any other only has them while neither walking nor the feet need them.
     *
     * @param feetKeep what the feet do not give up: a dash that has pushed already is only getting up, and a stride stays long
     */
    private static float handsLegs(Playing hands, Playing feet, float feetKeep, double now, float walk) {
        float keeps = hands.clip.keepsLegs(now);
        // With both letting go at once the legs would dip on the way: after a stride there is nothing to go back to.
        boolean passing = hands.clip.clip().layer() == Layer.FULL && feet != null && feet.clip.clip().contactTick() >= 0;
        return keeps + (1 - keeps) * (1 - (passing ? 0 : feetKeep)) * Layer.UPPER.legWeight(walk);
    }

    /** A turn of the hips as the torso can follow it: the same while it is small, and nothing after going right round. */
    private static float around(float degrees) { return (float) Math.toDegrees(Math.sin(Math.toRadians(degrees))); }
}
