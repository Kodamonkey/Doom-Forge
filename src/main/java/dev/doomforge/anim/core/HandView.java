package dev.doomforge.anim.core;

import java.util.Optional;

/**
 * One hand of the first-person view and what it holds, going from one clip to the next without a jump, neither in place nor
 * in speed. The weapon and the hand that casts need one each. Times as in {@link HalfMix}.
 */
public final class HandView {
    private final Seams<FpPart> first = new Seams<>(FpPart.class);
    private final Seams<FpPart> second = new Seams<>(FpPart.class);
    private ClipPlayback clip;

    /** @param ticks how long it takes to take over, as in {@link HalfMix#play} */
    public void play(ClipPlayback next, float ticks, double now) {
        float left = next.untilContact(now) - Blend.BEFORE_CONTACT;
        change(next, left >= 1 ? Math.min(ticks, left) : ticks, now);
    }

    /** The hand goes back to where Minecraft has it. */
    public void rest(double now) {
        if (clip != null) change(null, Blend.REST.ticks(), now);
    }

    /** Once in every tick: lets go of a clip that is over. */
    public void tick(double now) {
        if (clip != null && clip.ending(now)) rest(now);
    }

    /** When it changed last: no earlier moment can be asked for. */
    public double since() { return first.changed(); }

    public Optional<ClipPlayback> playing() { return Optional.ofNullable(clip); }

    public boolean still(double now) { return clip == null && first.over(now) && second.over(now); }

    public Seen of(FpPart part, double now) { return first.on(part, plain(clip, part, false, now), now); }

    /** The same of the hand with a second weapon, by the names of the first one: {@link ClipPlayback#sampleSecondHand}. */
    public Seen ofSecond(FpPart part, double now) { return second.on(part, plain(clip, part, true, now), now); }

    private void change(ClipPlayback next, float ticks, double now) {
        ClipPlayback old = clip;
        first.change(now, ticks, this::of, (p, t) -> plain(old, p, false, t), (p, t) -> plain(next, p, false, t));
        second.change(now, ticks, this::ofSecond, (p, t) -> plain(old, p, true, t), (p, t) -> plain(next, p, true, t));
        clip = next;
    }

    private static Seen plain(ClipPlayback clip, FpPart part, boolean second, double now) {
        return clip == null ? Seen.NOTHING : clip.plainFirstPerson(part, second, now);
    }
}
