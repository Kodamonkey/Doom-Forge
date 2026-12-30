package dev.doomforge.anim.core;

import java.util.Optional;

/**
 * One hand of the first-person view and what it holds, going from one clip to the next without a jump, neither in place nor
 * in speed. The weapon and the hand that casts need one each. Times as in {@link HalfMix}.
 */
public final class HandView {
    /** All that is drawn between two changes. */
    private record Drawn(ClipPlayback clip, Seams<FpPart> first, Seams<FpPart> second) {}

    private final Past<Drawn> past = new Past<>();
    private final Seams<FpPart> first = new Seams<>(FpPart.class);
    private final Seams<FpPart> second = new Seams<>(FpPart.class);
    private ClipPlayback clip;
    /** It is on its way to its rest, and not where the clip has it. */
    private boolean home;

    /** @param ticks how long it takes to take over, as in {@link HalfMix#play} */
    public void play(ClipPlayback next, float ticks, double now) {
        float left = next.untilContact(now) - Blend.BEFORE_CONTACT;
        change(next, false, left >= 1 ? Math.min(ticks, left) : ticks, now);
    }

    /** The hand goes back to where Minecraft has it: at once if something has cut what it was doing. */
    public void rest(double now) {
        if (clip == null) return;
        if (home) { // It is on its way already.
            clip = null;
            home = false;
            return;
        }
        change(null, false, (clip.cut() ? Blend.CUT : Blend.REST).ticks(), now);
    }

    /**
     * Once in every tick: lets go of a clip that is over, and of what it does only to end.
     *
     * @param pair it is one of two blades, which the way back takes through each other: too fast to be followed as the clip
     *             has it
     */
    public void tick(double now, boolean pair) {
        if (clip == null) return;
        if (clip.ending(now)) {
            rest(now);
        } else if (pair && !home && clip.homewards(now)) {
            change(clip, true, Blend.STANCE.ticks(), now);
        }
    }

    /** No earlier moment can be asked for. */
    public double since() { return past.since(first.changed()); }

    public Optional<ClipPlayback> playing() { return Optional.ofNullable(clip); }

    public boolean still(double now) { return clip == null && first.over(now) && second.over(now); }

    public Seen of(FpPart part, double now) {
        Drawn drawn = at(now);
        return drawn.first.on(part, plain(drawn.clip, part, false, now), now);
    }

    /** The same of the hand with a second weapon, by the names of the first one: {@link ClipPlayback#sampleSecondHand}. */
    public Seen ofSecond(FpPart part, double now) {
        Drawn drawn = at(now);
        return drawn.second.on(part, plain(drawn.clip, part, true, now), now);
    }

    private Drawn at(double now) {
        Drawn before = now < first.changed() ? past.at(now) : null;
        return before == null ? new Drawn(home ? null : clip, first, second) : before;
    }

    private void change(ClipPlayback next, boolean nextHome, float ticks, double now) {
        ClipPlayback old = home ? null : clip;
        ClipPlayback shown = nextHome ? null : next;
        past.add(new Drawn(old, first.copy(), second.copy()), first.changed(), now);
        first.change(now, p -> ticks, this::of, (p, t) -> plain(old, p, false, t), (p, t) -> plain(shown, p, false, t));
        second.change(now, p -> ticks, this::ofSecond, (p, t) -> plain(old, p, true, t), (p, t) -> plain(shown, p, true, t));
        clip = next;
        home = nextHome;
    }

    private static Seen plain(ClipPlayback clip, FpPart part, boolean second, double now) {
        return clip == null ? Seen.NOTHING : clip.plainFirstPerson(part, second, now);
    }
}
