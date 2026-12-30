package dev.doomforge.anim.core;

import java.util.EnumMap;
import java.util.Map;

/** The {@link Seam} of each part of something that is drawn. */
final class Seams<K extends Enum<K>> {
    /** Apart by less than this, two poses are the same: degrees, pixels and share. */
    private static final double SAME = 1e-3;
    /** Between the two moments that tell how fast a part goes, in ticks. */
    private static final float MOMENT = 0.05f;

    /** How long a part takes. */
    interface Lengths<K> {
        float of(K part);
    }

    /** Where a part is at some moment. */
    interface Poses<K> {
        Seen at(K part, double when);
    }

    private final Class<K> type;
    private final Map<K, Seam> joined;
    /** When something changed last. What was there before then is no longer known. */
    private double changed = Double.NEGATIVE_INFINITY;

    Seams(Class<K> type) {
        this.type = type;
        joined = new EnumMap<>(type);
    }

    /** It stays as this is now, whatever changes here. */
    Seams<K> copy() {
        Seams<K> copy = new Seams<>(type);
        copy.joined.putAll(joined);
        copy.changed = changed;
        return copy;
    }

    double changed() { return changed; }

    Seen on(K part, Seen after, double when) {
        Seam seam = joined.get(part);
        return seam == null ? after : seam.on(after, when);
    }

    /** One that is not over yet at this moment, or null. */
    Seam get(K part, double when) {
        Seam seam = joined.get(part);
        return seam == null || seam.over(when) ? null : seam;
    }

    boolean over(double when) { return joined.values().stream().allMatch(seam -> seam.over(when)); }

    /**
     * From now on the parts do something else. One for which it is the same goes on as it was.
     *
     * @param seen   all that is seen until now
     * @param before what the clips did, without what was still fading out
     * @param after  what they do now
     */
    void change(double now, Lengths<K> ticks, Poses<K> seen, Poses<K> before, Poses<K> after) {
        Map<K, Seam> next = new EnumMap<>(type);
        for (K part : type.getEnumConstants()) {
            Seen to = after.at(part, now);
            Seen toSoon = after.at(part, now + MOMENT);
            if (same(before.at(part, now), to) && same(before.at(part, now + MOMENT), toSoon)) continue;
            Seen from = seen.at(part, now);
            // How it went until now, and not how it would have gone on: a clip may have ended just now.
            Seen soon = changed == now ? seen.at(part, now + MOMENT) : onwards(seen.at(part, now - MOMENT), from);
            next.put(part, Seam.between(from, soon, to, toSoon, MOMENT, now, ticks.of(part)));
        }
        joined.putAll(next);
        changed = now;
    }

    /** As far again from {@code b} as {@code a} was behind it. */
    private static Seen onwards(Seen a, Seen b) {
        return new Seen(b.set() == null ? null : b.set().times(a.set().back()).times(b.set()),
                b.add().plus(b.add().plus(a.add(), -1).unwound(), 1), 2 * b.share() - a.share());
    }

    private static boolean same(Seen a, Seen b) {
        PartPose p = a.add().plus(b.add(), -1).unwound();
        return Math.abs(a.share() - b.share()) < SAME && (a.set() == null || a.share() == 0 || a.set().from(b.set()) < SAME)
                && Math.abs(p.rotX()) < SAME && Math.abs(p.rotY()) < SAME && Math.abs(p.rotZ()) < SAME
                && Math.abs(p.offX()) < SAME && Math.abs(p.offY()) < SAME && Math.abs(p.offZ()) < SAME;
    }
}
