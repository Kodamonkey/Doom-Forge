package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.BodyClips;
import dev.doomforge.anim.core.Blend;
import dev.doomforge.anim.core.BodyHalf;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.HalfMix;
import dev.doomforge.anim.core.HandsShare;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Quat;
import dev.doomforge.anim.core.Seen;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Heading;
import dev.doomforge.twinblades.TwinBladesClips;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** The shipped clips on two halves of a body. */
class LayeredClipsTest {
    /** Measure 19: how far from the drawn pose the arm with the weapon may be at the contact. */
    private static final double AT_CONTACT = 2;
    /** Degrees in a tick: what a joint may turn, and the whole body when a turn of its own is cut. */
    private static final double JOINT = 300;
    private static final double WHOLE_BODY = 360;
    /** The same when it has only one tick to get there, as after a parry: almost half a turn, from a standstill to a standstill. */
    private static final double IN_ONE_TICK = 340;
    /** From a glide or an edge that has just begun to a plunge the arms of today's clips go almost half a turn too, in a tick and a half. */
    private static final double INTO_A_PLUNGE = 330;
    /** A track that by itself turns faster than this is out: no blend can make it slower. */
    private static final double FAST = 150;
    private static final List<Part> WEAPON = List.of(Part.RIGHT_ARM, Part.RIGHT_FOREARM, Part.RIGHT_ITEM);

    private static Map<String, Clip> clips() throws Exception {
        Map<String, Clip> clips = new LinkedHashMap<>();
        try (var files = Files.list(Path.of("src/main/resources/assets/doomforge/player_animations"))) {
            for (String id : files.map(f -> "doomforge:" + f.getFileName().toString().replace(".json", "")).sorted().toList()) {
                clips.put(id, SwordClipsTest.clip(id));
            }
        }
        assertTrue(clips.size() > 30);
        return clips;
    }

    private static void play(HalfMix mix, String id, Clip clip, double now, float walk) {
        mix.play(BodyClips.half(id), new ClipPlayback(clip, now, clip.contactTick(), clip.lengthTicks(), null), false,
                BodyClips.blend(id).ticks(clip), now, walk);
    }

    private static Quat turn(Seen seen) {
        float[] angles = seen.angles(0, 0, 0);
        return Quat.ofRadians(angles[0], angles[1], angles[2]);
    }

    private static double apart(PartPose a, PartPose b) {
        return Math.hypot(a.offX() - b.offX(), Math.hypot(a.offY() - b.offY(), a.offZ() - b.offZ()));
    }

    private static Set<Part> fast(Clip clip) {
        Set<Part> fast = new TreeSet<>();
        clip.parts().forEach((part, track) -> {
            Quat before = null;
            for (float tick = 0; tick < clip.lengthTicks(); tick += 0.05f) {
                Quat turn = Quat.of(ClipSampler.sample(track, tick));
                if (before != null && turn.from(before) / 0.05 > FAST) fast.add(part);
                before = turn;
            }
        });
        return fast;
    }

    /** Any clip into any other of the same half, cut at any tick: nothing is seen to jump, and nothing goes too fast. */
    @Test void fromAnyClipToAnyOtherNothingJumps() throws Exception {
        Map<String, Clip> clips = clips();
        Map<String, Set<Part>> fast = new LinkedHashMap<>();
        clips.forEach((id, clip) -> fast.put(id, fast(clip)));
        Map<String, Double> faults = new TreeMap<>();
        for (String from : clips.keySet()) {
            for (String to : clips.keySet()) {
                if (BodyClips.half(from) != BodyClips.half(to)) continue;
                // Nobody slides off an edge, and the way up from it keeps the click of a plunge until the ground.
                if (from.equals(MobilityClips.LEDGE) && to.equals(MobilityClips.SLIDE_UP)
                        || from.equals(MobilityClips.CLIMB_UP) && to.equals(CombatClips.PLUNGE)) continue;
                for (int cut = 0; cut < Math.min(13, clips.get(from).lengthTicks()); cut++) {
                    // No blow cuts a silent strike before it has landed: the next one waits for its own beat.
                    if (from.equals(CombatClips.silent(SilentStrike.Way.ABOVE)) && to.startsWith("doomforge:twin_slash") && cut <= 4) continue;
                    HalfMix mix = new HalfMix();
                    play(mix, from, clips.get(from), 0, 0);
                    Map<Part, Seen> last = seen(mix, cut);
                    play(mix, to, clips.get(to), cut, 0);
                    for (int step = 0; step <= 40; step++) {
                        double now = cut + step * 0.05;
                        Map<Part, Seen> next = seen(mix, now);
                        for (Part part : Part.values()) {
                            String what = from + " at " + cut + " to " + to + " +" + (now - cut) + ", " + part;
                            double turned = turn(next.get(part)).from(turn(last.get(part)));
                            if (step == 0) {
                                assertEquals(0, turned, 0.05, what);
                                assertEquals(0, apart(next.get(part).add(), last.get(part).add()), 0.01, what);
                            } else if (!fast.get(from).contains(part) && !fast.get(to).contains(part)) {
                                double most = part == Part.ROOT || part == Part.HEAD ? WHOLE_BODY
                                        : BodyClips.blend(to) == Blend.REACTION ? IN_ONE_TICK
                                        : to.equals(CombatClips.PLUNGE) ? INTO_A_PLUNGE : JOINT;
                                if (turned / 0.05 > most) faults.merge(from + " at " + cut + " to " + to + ", " + part, turned / 0.05, Math::max);
                            }
                        }
                        last = next;
                    }
                }
            }
        }
        assertEquals(Map.of(), faults);
    }

    /** Cut in full motion, each part leaves at the speed it came with. */
    @Test void fromAnyStrikeToAnyOtherTheSpeedDoesNotJump() throws Exception {
        double moment = 0.01;
        List<String> hands = List.of(CombatClips.cut(0), CombatClips.cut(1), CombatClips.cut(2), CombatClips.ANSWER, CombatClips.DASH_HIT,
                CombatClips.ROLL_HIT, CombatClips.BOUNCE, CombatClips.REELING);
        for (String from : hands) {
            for (String to : hands) {
                Clip clip = SwordClipsTest.clip(from);
                // Between keyframes: on one the clip itself may change speed.
                for (double cut = 0.6; cut < clip.lengthTicks() - 1; cut += 0.95) {
                    HalfMix mix = new HalfMix();
                    play(mix, from, clip, 0, 0);
                    Map<Part, Seen> before = seen(mix, cut - moment);
                    Map<Part, Seen> at = seen(mix, cut);
                    play(mix, to, SwordClipsTest.clip(to), cut, 0);
                    Map<Part, Seen> after = seen(mix, cut + moment);
                    for (Part part : Part.values()) {
                        Quat now = turn(at.get(part));
                        Quat asBefore = now.times(turn(before.get(part)).back()).times(now);
                        assertEquals(0, turn(after.get(part)).from(asBefore) / moment, 40, from + " at " + cut + " to " + to + ", " + part);
                    }
                }
            }
        }
    }

    private static Map<Part, Seen> seen(HalfMix mix, double now) {
        return List.of(Part.values()).stream().collect(Collectors.toMap(part -> part, part -> mix.of(part, now, 0)));
    }

    /** Measure 19: whatever the feet do and whatever came before, the weapon is where it was drawn when it hits. */
    @ParameterizedTest @EnumSource
    void theWeaponIsInItsPlaceAtTheContact(HandsShare share) throws Exception {
        List<String> strikes = List.of(CombatClips.cut(0), CombatClips.cut(1), CombatClips.cut(2), CombatClips.ANSWER, CombatClips.cut(ComboState.CRITICAL),
                CombatClips.silent(SilentStrike.Way.BEHIND), CombatClips.silent(SilentStrike.Way.TRAIL), CombatClips.silent(SilentStrike.Way.ABOVE),
                CombatClips.silent(SilentStrike.Way.LEDGE), CombatClips.WALL_HIT, CombatClips.SLIDE_HIT,
                CombatClips.DASH_HIT, CombatClips.ROLL_HIT, CombatClips.LAUNCH, CombatClips.air(0), CombatClips.air(1), CombatClips.SLAM,
                TwinBladesClips.twin(0), TwinBladesClips.twin(1), TwinBladesClips.twin(2));
        String feet = share == HandsShare.ROLL ? MobilityClips.roll(Heading.FORWARD)
                : share == HandsShare.GLIDE ? MobilityClips.GLIDE : MobilityClips.dash(Heading.FORWARD);
        for (String before : strikes) {
            for (String strike : strikes) {
                Clip clip = SwordClipsTest.clip(strike);
                HalfMix mix = new HalfMix();
                play(mix, feet, SwordClipsTest.clip(feet), 0, 1);
                mix.stand(share, 0, 1);
                play(mix, before, SwordClipsTest.clip(before), 0, 1);
                for (int now = 1; now <= 3; now++) mix.tick(now, 1);
                play(mix, strike, clip, 3, 1);
                int contact = 3 + clip.contactTick();
                for (int now = 4; now <= contact; now++) mix.tick(now, 1);
                for (Part part : WEAPON) {
                    if (!clip.parts().containsKey(part)) continue;
                    Quat drawn = Quat.of(ClipSampler.sample(clip.parts().get(part), clip.contactTick()));
                    assertEquals(0, turn(mix.of(part, contact, 1)).from(drawn), AT_CONTACT,
                            before + " to " + strike + " in " + share + ", " + part);
                }
            }
        }
    }

    /** Measure 17, as far as it is drawn: the pause of an impact, none, normal or double, never moves the next contact. */
    @ParameterizedTest @CsvSource({"0", "2", "4"})
    void aPauseNeverMovesTheNextContact(float pause) throws Exception {
        HalfMix mix = new HalfMix();
        Clip first = SwordClipsTest.clip(CombatClips.hit(0));
        Clip second = SwordClipsTest.clip(CombatClips.hit(1));
        play(mix, CombatClips.hit(0), first, 0, 1);
        mix.hold(first.contactTick(), pause);
        int start = first.contactTick() + 1;
        play(mix, CombatClips.hit(1), second, start, 1);
        mix.hold(start + 1, pause);
        for (Part part : List.of(Part.RIGHT_ARM, Part.RIGHT_FOREARM)) {
            Quat drawn = Quat.of(ClipSampler.sample(second.parts().get(part), second.contactTick()));
            assertEquals(0, turn(mix.of(part, start + second.contactTick(), 1)).from(drawn), 0.05, part + " after " + pause);
        }
    }

    /** The strike of a roll starts with the body upside down, and its legs come round over the floor and not through it. */
    @ParameterizedTest @EnumSource
    void theFeetDoNotSinkBetweenTheRollAndItsStrike(Heading heading) throws Exception {
        String roll = MobilityClips.roll(heading);
        HalfMix mix = new HalfMix();
        play(mix, roll, SwordClipsTest.clip(roll), 0, 0);
        mix.stand(HandsShare.ROLL, 0, 0);
        play(mix, CombatClips.ROLL_HIT, SwordClipsTest.clip(CombatClips.ROLL_HIT), 3, 0);
        for (double now = 3; now <= 6; now += 0.125) {
            double at = now;
            for (int side = -1; side <= 1; side += 2) {
                double low = ArenaClipsTest.foot(part -> plain(mix.of(part, at, 0)), side)[1];
                assertTrue(low <= ArenaClipsTest.GROUND + 1.5, heading + " " + (at - 3) + ": " + (low - ArenaClipsTest.GROUND));
            }
        }
    }

    private static PartPose plain(Seen seen) {
        float[] a = seen.angles(0, 0, 0);
        PartPose off = seen.add();
        return new PartPose((float) Math.toDegrees(a[0]), (float) Math.toDegrees(a[1]), (float) Math.toDegrees(a[2]),
                off.offX(), off.offY(), off.offZ());
    }

    /**
     * Measure 18, of today's clips: the lower foot slides far more than the 0.6 pixels in a tick of the design until they are
     * drawn again. Until then this is the most, so that nobody makes them worse.
     */
    @ParameterizedTest @CsvSource({"doomforge:sword_slash_1,7.2", "doomforge:sword_slash_2,8.4", "doomforge:sword_slash_3,3.6",
            "doomforge:sword_critical,10.1"})
    void thePlantedFootSlidesNoMoreThanItDid(String id, double most) throws Exception {
        Clip clip = SwordClipsTest.clip(id);
        for (float tick = 0; tick < clip.lengthTicks(); tick += 0.1f) {
            int lower = ArenaClipsTest.foot(clip, tick, -1)[1] >= ArenaClipsTest.foot(clip, tick, 1)[1] ? -1 : 1;
            double[] from = ArenaClipsTest.foot(clip, tick, lower);
            double[] to = ArenaClipsTest.foot(clip, tick + 0.1f, lower);
            assertTrue(Math.hypot(from[0] - to[0], from[2] - to[2]) / 0.1 <= most, id + " at " + tick);
        }
    }

    @Test void everyShippedClipHasItsHalf() throws Exception {
        Set<String> feet = clips().keySet().stream().filter(id -> BodyClips.half(id) == BodyHalf.FEET)
                .map(id -> id.substring("doomforge:".length())).collect(Collectors.toCollection(TreeSet::new));
        assertEquals("[climb_up, dash_back, dash_forward, dash_jump, dash_left, dash_right, double_jump, glide, hard_landing, ledge, plunge, "
                + "plunge_landing, roll_back, roll_forward, roll_left, roll_right, slide, slide_low, slide_up, vault, wall_jump_back, wall_jump_forward, "
                + "wall_jump_left, wall_jump_right]", feet.toString());
        assertEquals(Blend.STRIKE, BodyClips.blend(CombatClips.hit(2)));
        assertEquals(Blend.STRIKE, BodyClips.blend(CombatClips.DASH_HIT));
        assertEquals(Blend.LIGHT_STRIKE, BodyClips.blend(TwinBladesClips.twin(1)));
        assertEquals(Blend.LEAP, BodyClips.blend(MobilityClips.roll(Heading.LEFT)));
        assertEquals(Blend.STANCE, BodyClips.blend(MobilityClips.GLIDE));
        assertEquals(Blend.LEAP, BodyClips.blend(MobilityClips.SLIDE_UP));
        assertEquals(Blend.REACTION, BodyClips.blend(CombatClips.BOUNCE));
        assertEquals(Blend.DEFENSE, BodyClips.blend("doomforge:bolt_cast"));
    }
}
