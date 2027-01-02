package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.mobility.core.Stance;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Two clips on one body: who has what, and nothing that jumps. */
class HalfMixTest {
    private static final float WALKING = 1;
    private static final float STILL = 0;
    /** Every part at these degrees: what is seen tells whose it is. */
    private static final Clip SLASH = clip(Layer.UPPER, 10, 4, false, 10);
    private static final Clip LUNGE = clip(Layer.FULL, 10, 4, false, 10);
    private static final Clip GUARD = clip(Layer.UPPER, 10, -1, true, 30);
    private static final Clip SPELL = new Clip(10, -1, Layer.UPPER, true, GUARD.parts(), Map.of(FpPart.INDEX, GUARD.parts().get(Part.RIGHT_ARM)));
    private static final Clip GLIDE = clip(Layer.FULL, 10, -1, true, 40);
    private static final Clip DASH = clip(Layer.FULL, 12, 6, false, 50);
    private static final Clip ROLL = clip(Layer.FULL, 10, 6, false, 60);

    /** What the torso takes of the hips of {@link #SLASH} when the legs have something else to do. */
    private static final float LEANS = (float) Math.toDegrees(Math.sin(Math.toRadians(10))) / 2;

    private final HalfMix mix = new HalfMix();

    private static Clip clip(Layer layer, int length, int contact, boolean loop, float degrees) {
        Map<Part, Track> parts = new EnumMap<>(Part.class);
        for (Part part : Part.values()) {
            parts.put(part, new Track(part.defaultMode(), List.of(new Keyframe(0, new PartPose(degrees, 0, 0, 0, 0, 0), Ease.LINEAR))));
        }
        return new Clip(length, contact, layer, loop, parts, Map.of());
    }

    private void play(BodyHalf half, Clip clip, double now, float walk) {
        mix.play(half, new ClipPlayback(clip, now, clip.contactTick(), clip.lengthTicks(), null), false, 1, now, walk);
    }

    private float x(Part part, double now, float walk) { return x(mix.of(part, now, walk)); }

    private static float x(Seen seen) { return (float) Math.toDegrees(seen.angles(0, 0, 0)[0]); }

    @Test void nothingPlaysNothingMoves() {
        assertTrue(mix.still(0));
        for (Part part : Part.values()) assertTrue(mix.of(part, 0, 0).nothing());
    }

    @Test void aStrikeAloneIsWhatItIsToday() {
        play(BodyHalf.HANDS, SLASH, 0, STILL);
        assertEquals(10, x(Part.RIGHT_LEG, 2, STILL), 1e-3f);
        assertEquals(10, x(Part.BODY, 2, STILL), 1e-3f);
        assertTrue(mix.of(Part.RIGHT_LEG, 2, WALKING).nothing(), "the walk has the legs");
        assertEquals(1, mix.of(Part.RIGHT_ARM, 2, WALKING).share());
    }

    @Test void overAGlideTheStrikeHasItsArmAndHalfTheTorso() {
        play(BodyHalf.FEET, GLIDE, 0, WALKING);
        mix.stand(HandsShare.of(Stance.GLIDE), 0, WALKING);
        play(BodyHalf.HANDS, SLASH, 10, WALKING);
        assertEquals(40, x(Part.ROOT, 13, STILL), 1e-3f);
        assertEquals(40, x(Part.LEFT_SHIN, 13, STILL), 1e-3f);
        assertEquals(25 + LEANS / 2, x(Part.BODY, 13, STILL), 1e-3f);
        assertEquals(10, x(Part.RIGHT_ARM, 13, STILL), 1e-3f);
        assertEquals(40, x(Part.LEFT_ARM, 13, STILL), 1e-3f);
        for (double t = 10; t <= 21; t++) mix.tick(t, STILL);
        assertEquals(40, x(Part.RIGHT_ARM, 24.5, STILL), 1e-3f, "and the wing is back");
    }

    @Test void inADashTheOtherArmGoesWithTheDash() {
        play(BodyHalf.FEET, DASH, 0, WALKING);
        mix.stand(HandsShare.DASH, 0, WALKING);
        play(BodyHalf.HANDS, SLASH, 2, WALKING);
        assertEquals(50, x(Part.LEFT_FOREARM, 5, WALKING), 1e-3f);
        assertEquals(10, x(Part.RIGHT_FOREARM, 5, WALKING), 1e-3f);
        assertEquals(10 + LEANS, x(Part.BODY, 5, WALKING), 1e-3f);
        assertEquals(50, x(Part.RIGHT_LEG, 5, WALKING), 1e-3f);
    }

    @Test void onceADashHasPushedTheOtherArmGoesBackToTheStrike() {
        play(BodyHalf.FEET, DASH, 0, WALKING);
        mix.stand(HandsShare.DASH, 0, WALKING);
        play(BodyHalf.HANDS, GUARD, 2, WALKING);
        float before = 50;
        for (double t = 6; t < 12; t += 0.25) {
            if (t == Math.floor(t)) mix.tick(t, WALKING);
            float at = x(Part.LEFT_ARM, t, WALKING);
            assertTrue(at <= before + 1e-3f && before - at < 4, "at " + t + " from " + before + " to " + at);
            before = at;
        }
        assertEquals(30, before, 1e-3f);
    }

    /** Both let go of the legs at about the same time: between them they still have them all. */
    @Test void aLungeCutLateIntoADashDoesNotDip() {
        play(BodyHalf.FEET, DASH, 0, STILL);
        mix.stand(HandsShare.DASH, 0, STILL);
        for (int t = 1; t < 5; t++) mix.tick(t, STILL);
        play(BodyHalf.HANDS, LUNGE, 5, STILL);
        for (double t = 9; t < 15; t += 0.25) {
            if (t == Math.floor(t)) mix.tick(t, STILL);
            assertEquals(10, x(Part.RIGHT_LEG, t, STILL), 1e-3f, "at " + t);
        }
    }

    /** A roll to a side ends upright, but still turning fast. */
    @Test void whatEndsTurningDoesNotSwingPastItsRest() {
        Map<Part, Track> parts = new EnumMap<>(Part.class);
        parts.put(Part.ROOT, new Track(Part.ROOT.defaultMode(), List.of(new Keyframe(0, new PartPose(0, -400, 0, 0, 0, 0), Ease.LINEAR),
                new Keyframe(10, PartPose.ZERO, Ease.LINEAR))));
        play(BodyHalf.FEET, new Clip(10, -1, Layer.FULL, false, parts, Map.of()), 0, STILL);
        for (double t = 1; t < 20; t += 0.125) {
            if (t == Math.floor(t)) mix.tick(t, STILL);
            float turned = mix.of(Part.ROOT, t, STILL).add().rotY();
            if (t >= 10) assertTrue(Math.abs(turned) < 7, "at " + t + " it is at " + turned);
        }
    }

    @Test void inAMirrorTheOtherArmIsTheRightOne() {
        play(BodyHalf.FEET, DASH, 0, WALKING);
        mix.stand(HandsShare.DASH, 0, WALKING);
        mix.play(BodyHalf.HANDS, new ClipPlayback(SLASH, 2, 4, 10, null), true, 1, 2, WALKING);
        assertEquals(50, x(Part.RIGHT_ARM, 5, WALKING), 1e-3f);
        assertEquals(10, x(Part.LEFT_ARM, 5, WALKING), 1e-3f);
    }

    /** The strike out of a dash is drawn with its own stride. On a wall not even that one has the legs. */
    @Test void aStrikeOfTheWholeBodyTakesTheLegsWhereItMay() {
        play(BodyHalf.FEET, GLIDE, 0, WALKING);
        mix.stand(HandsShare.DASH, 0, WALKING);
        play(BodyHalf.HANDS, LUNGE, 2, WALKING);
        assertEquals(10, x(Part.RIGHT_LEG, 5, WALKING), 1e-3f);
        assertEquals(40, x(Part.RIGHT_LEG, 9, WALKING), 1e-3f, "and gives them back after its contact");
        mix.stand(HandsShare.of(Stance.WALL_LEFT), 10, WALKING);
        play(BodyHalf.HANDS, LUNGE, 20, WALKING);
        assertEquals(40, x(Part.RIGHT_LEG, 23, WALKING), 1e-3f);
    }

    /** What is left of a dash after its push is only getting up: over a stride it would close the legs and open them again. */
    @Test void onceADashHasPushedTheStrideGoesOnStandingStill() {
        play(BodyHalf.FEET, DASH, 0, STILL);
        mix.stand(HandsShare.DASH, 0, STILL);
        play(BodyHalf.HANDS, LUNGE, 4, STILL);
        for (int t = 5; t < 9; t++) mix.tick(t, STILL);
        for (double t = 9; t < 14; t += 0.25) {
            if (t == Math.floor(t)) mix.tick(t, STILL);
            assertEquals(10, x(Part.RIGHT_LEG, t, STILL), 1e-3f, "at " + t);
        }
        assertEquals(0, mix.of(Part.RIGHT_LEG, 13.5, WALKING).share(), 1e-3f, "a player who moves on walks");
    }

    @Test void theArmsStayInARollUntilItOpens() {
        play(BodyHalf.FEET, ROLL, 0, WALKING);
        mix.stand(HandsShare.of(Stance.ROLL), 0, WALKING);
        play(BodyHalf.HANDS, SPELL, 2, WALKING);
        for (int t = 2; t < 7; t++) {
            mix.tick(t, WALKING);
            assertEquals(60, x(Part.RIGHT_ARM, t + 0.5, WALKING), 1e-3f, "at " + t);
        }
        mix.tick(7, WALKING);
        assertEquals(60, x(Part.RIGHT_ARM, 7, WALKING), 1e-3f);
        assertEquals(30, x(Part.RIGHT_ARM, 8, WALKING), 1e-3f);
        mix.stop(BodyHalf.HANDS, 8, WALKING);
        play(BodyHalf.FEET, ROLL, 20, WALKING);
        play(BodyHalf.HANDS, SLASH, 23, WALKING);
        assertEquals(10, x(Part.RIGHT_ARM, 25.5, WALKING), 1e-3f, "a strike comes out of it at once");
    }

    /** From tick 2 of a roll the guard stops blows: whoever is behind it has to see it. */
    @Test void theGuardShowsInARollAsSoonAsItWorks() {
        play(BodyHalf.FEET, ROLL, 0, WALKING);
        mix.stand(HandsShare.ROLL, 0, WALKING);
        play(BodyHalf.HANDS, GUARD, 1, WALKING);
        mix.tick(1, WALKING);
        assertEquals(60, x(Part.RIGHT_ARM, 1.9, WALKING), 1e-3f);
        for (int t = 2; t < 4; t++) mix.tick(t, WALKING);
        assertEquals(30, x(Part.RIGHT_ARM, 3.5, WALKING), 1e-3f);
    }

    @Test void whatIsCutLetsGoInHalfTheTimeOfWhatEnds() {
        play(BodyHalf.HANDS, SLASH, 0, STILL);
        mix.stop(BodyHalf.HANDS, 2, STILL);
        assertFalse(mix.still(4.9));
        assertTrue(mix.still(5));
        play(BodyHalf.HANDS, SLASH, 10, STILL);
        for (int t = 11; t <= 20; t++) mix.tick(t, STILL);
        assertFalse(mix.still(25.9));
        play(BodyHalf.HANDS, GUARD, 30, STILL);
        mix.stop(BodyHalf.HANDS, 35, STILL);
        assertFalse(mix.still(40.9), "a guard is let go, and not cut");
    }

    /** The arms have to be in their place at the contact, and the body that was lying takes the time it needs. */
    @Test void aBlowOutOfAGlideDoesNotStandTheBodyUpAtOnce() {
        mix.play(BodyHalf.FEET, new ClipPlayback(clip(Layer.FULL, 10, -1, true, 70), 0, -1, 10, null), false, 4, HandsShare.GLIDE, 0, STILL);
        mix.tick(HandsShare.GLIDE, 5, STILL);
        mix.play(BodyHalf.HANDS, new ClipPlayback(SLASH, 10, 3, 10, null), false, 2, 10, STILL);
        mix.stop(BodyHalf.FEET, 10, STILL);
        mix.tick(HandsShare.GROUND, 10, STILL);
        float before = 70;
        for (double t = 10; t <= 14; t += 0.25) {
            float at = x(Part.ROOT, t, STILL);
            assertTrue(before - at < 8, "at " + t + " from " + before + " to " + at);
            before = at;
        }
        assertEquals(10, before, 1e-3f);
        assertEquals(10, x(Part.RIGHT_ARM, 12.5, STILL), 1e-3f);
    }

    @Test void walkingTheTorsoTakesHalfTheTurnOfTheHips() {
        Track turned = new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(0, 30, 0, 0, 0, 0), Ease.LINEAR)));
        Clip blow = new Clip(10, 4, Layer.UPPER, false, Map.of(Part.ROOT, turned, Part.BODY, turned), Map.of());
        play(BodyHalf.HANDS, blow, 0, WALKING);
        assertEquals(30 + Math.toDegrees(0.5) / 2, mix.of(Part.BODY, 2, WALKING).add().rotY(), 0.01);
        assertEquals(30, mix.of(Part.BODY, 2, STILL).add().rotY(), 1e-3);
    }

    /** The lean of a strike too, or its blade would go over whoever it was drawn for. */
    @Test void walkingTheTorsoTakesHalfTheLeanOfTheHips() {
        Track leaning = new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(20, 0, -10, 0, 0, 0), Ease.LINEAR)));
        play(BodyHalf.HANDS, new Clip(10, 4, Layer.UPPER, false, Map.of(Part.ROOT, leaning), Map.of()), 0, WALKING);
        PartPose torso = mix.of(Part.BODY, 2, WALKING).add();
        assertEquals(Math.toDegrees(Math.sin(Math.toRadians(20))) / 2, torso.rotX(), 0.01);
        assertEquals(Math.toDegrees(Math.sin(Math.toRadians(-10))) / 2, torso.rotZ(), 0.01);
    }

    private static Track still(Part part, PartPose pose) { return new Track(part.defaultMode(), List.of(new Keyframe(0, pose, Ease.LINEAR))); }

    private static double[] fist(HalfMix mix, double now) {
        PartPose body = mix.of(Part.BODY, now, STILL).add();
        return new Arm(mix.of(Part.LEFT_ARM, now, STILL).set(), mix.of(Part.LEFT_FOREARM, now, STILL).set(), 1).fist(body);
    }

    /** With one hand on an edge, a strike turns the torso and the hand stays. */
    @Test void theHandThatHoldsOnStaysWhileTheOtherStrikes() {
        Clip hangs = new Clip(40, -1, Layer.FULL, true, Map.of(Part.LEFT_ARM, still(Part.LEFT_ARM, new PartPose(-100, 0, -4, 0, 0, 0)),
                Part.LEFT_FOREARM, still(Part.LEFT_FOREARM, new PartPose(-60, 0, 0, 0, 0, 0)), Part.BODY, still(Part.BODY, PartPose.ZERO)), Map.of());
        Clip blow = new Clip(10, 4, Layer.FULL, false, Map.of(Part.BODY, still(Part.BODY, new PartPose(10, 40, 0, 0, 0, 0))), Map.of());
        play(BodyHalf.FEET, hangs, 0, STILL);
        mix.stand(HandsShare.LEDGE, 0, STILL);
        double[] before = fist(mix, 9.9);
        play(BodyHalf.HANDS, blow, 10, STILL);
        for (double t = 10; t < 26; t += 0.25) {
            if (t == Math.floor(t)) mix.tick(t, STILL);
            double[] at = fist(mix, t);
            // While it goes from one to the other, and here in a single tick, the arm and the torso each go their own way.
            boolean between = t <= 11 || t >= 20 && t < 24;
            assertEquals(0, Math.hypot(at[0] - before[0], Math.hypot(at[1] - before[1], at[2] - before[2])), between ? 1 : 0.1, "at " + t);
        }
        assertEquals(28, mixAt(hangs, blow).add().rotY(), 0.1, "and the torso did turn");
    }

    private static Seen mixAt(Clip feet, Clip hands) {
        HalfMix mix = new HalfMix();
        mix.play(BodyHalf.FEET, new ClipPlayback(feet, 0, -1, 40, null), false, 1, HandsShare.LEDGE, 0, STILL);
        mix.play(BodyHalf.HANDS, new ClipPlayback(hands, 5, 4, 10, null), false, 1, 5, STILL);
        return mix.of(Part.BODY, 9, STILL);
    }

    /** Getting up out of a slide or of a landing because of something the hands do takes as long as any other stance. */
    @Test void aBlowDoesNotStandUpAtOnceABodyThatIsDown() {
        Clip down = new Clip(10, -1, Layer.FULL, true, Map.of(Part.ROOT, still(Part.ROOT, new PartPose(-50, 0, 0, 0, 8, 0))), Map.of());
        mix.play(BodyHalf.FEET, new ClipPlayback(down, 0, -1, 10, null), false, 4, HandsShare.SLIDE, 0, STILL);
        mix.tick(HandsShare.SLIDE, 5, STILL);
        play(BodyHalf.HANDS, LUNGE, 10, STILL);
        mix.stop(BodyHalf.FEET, 10, STILL);
        mix.tick(HandsShare.GROUND, 10, STILL);
        float before = 8;
        for (double t = 10; t <= 14; t += 0.25) {
            float at = mix.of(Part.ROOT, t, STILL).add().offY();
            assertTrue(before - at < 1.1, "at " + t + " from " + before + " to " + at);
            before = at;
        }
        assertEquals(0, before, 1e-3f);
        assertEquals(10, x(Part.RIGHT_ARM, 13.5, STILL), 1e-3f);
    }

    /** What the body does when nothing else plays: below everything, and it gives way to the walk. */
    @Test void aBodyAtRestWaitsUnderWhateverPlays() {
        mix.rest(new ClipPlayback(GUARD, 0, -1, 10, null), false, 0, STILL);
        assertTrue(mix.of(Part.RIGHT_ARM, 1, STILL).share() < 0.5, "little by little");
        assertEquals(30, x(Part.RIGHT_ARM, 6, STILL), 1e-3f);
        assertEquals(30, x(Part.RIGHT_LEG, 6, STILL), 1e-3f);
        assertTrue(mix.of(Part.RIGHT_LEG, 6, WALKING).nothing(), "the walk has the legs");
        assertTrue(mix.of(Part.LEFT_ARM, 6, WALKING).share() < 0.3, "and swings the free arm");
        assertEquals(0, mix.of(Part.BODY, 6, WALKING).share(), 1e-6);
        assertTrue(mix.of(Part.RIGHT_ARM, 6, WALKING).share() > 0.4, "the weapon stays at its side");
        assertTrue(mix.playing(BodyHalf.HANDS).isEmpty() && mix.playing(BodyHalf.FEET).isEmpty());
        assertFalse(mix.still(6));
        play(BodyHalf.HANDS, SLASH, 10, STILL);
        assertEquals(10, x(Part.RIGHT_ARM, 13, STILL), 1e-3f);
        for (int t = 11; t <= 21; t++) mix.tick(t, STILL);
        assertEquals(30, x(Part.RIGHT_ARM, 27, STILL), 1e-3f);
        mix.rest(null, false, 30, STILL);
        assertTrue(mix.of(Part.RIGHT_ARM, 36, STILL).nothing());
        assertTrue(mix.still(36));
    }

    @Test void aSpellWithOneHandLeavesTheOtherAtRest() {
        Clip guard = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.LEFT_ARM, GUARD.parts().get(Part.LEFT_ARM)), Map.of());
        mix.rest(new ClipPlayback(clip(Layer.UPPER, 40, -1, true, 20), 0, -1, 40, null), false, 0, STILL);
        play(BodyHalf.HANDS, guard, 10, STILL);
        assertEquals(20, x(Part.RIGHT_ARM, 15, STILL), 1e-3f);
        assertEquals(30, x(Part.LEFT_ARM, 15, STILL), 1e-3f);
    }

    @Test void sittingNoClipHasTheLegs() {
        mix.stand(HandsShare.CARRIED, 0, STILL);
        play(BodyHalf.HANDS, LUNGE, 0, STILL);
        play(BodyHalf.FEET, GLIDE, 0, STILL);
        assertTrue(mix.of(Part.ROOT, 3, STILL).nothing());
        assertEquals(10, x(Part.RIGHT_ARM, 3, STILL), 1e-3f);
    }

    @Test void eachHalfStopsAlone() {
        play(BodyHalf.FEET, GLIDE, 0, STILL);
        play(BodyHalf.HANDS, GUARD, 0, STILL);
        mix.stop(BodyHalf.FEET, 5, STILL);
        assertTrue(mix.playing(BodyHalf.FEET).isEmpty());
        assertEquals(GUARD, mix.playing(BodyHalf.HANDS).orElseThrow().clip());
        mix.stop(BodyHalf.HANDS, 6, STILL);
        assertFalse(mix.still(11.9));
        assertTrue(mix.still(12));
        assertTrue(mix.of(Part.RIGHT_ARM, 12, STILL).nothing());
    }

    @Test void theLongBlendOfTheFeetGoesOnWhenAStrikeBegins() {
        play(BodyHalf.FEET, GLIDE, 0, STILL);
        mix.stand(HandsShare.GLIDE, 0, STILL);
        HalfMix alone = new HalfMix();
        alone.play(BodyHalf.FEET, new ClipPlayback(GLIDE, 0, -1, 10, null), false, 4, 0, STILL);
        alone.stand(HandsShare.GLIDE, 0, STILL);
        float before = x(alone.of(Part.RIGHT_LEG, 1.5, STILL));
        alone.play(BodyHalf.HANDS, new ClipPlayback(SLASH, 1, 4, 10, null), false, 2, 1, STILL);
        assertEquals(before, x(alone.of(Part.RIGHT_LEG, 1.5, STILL)), 1e-4f);
    }

    /** The blend of a strike is over half a tick before its contact, even if it was given longer. */
    @Test void aBlendNeverReachesTheContact() {
        mix.play(BodyHalf.HANDS, new ClipPlayback(SLASH, 0, 2, 10, null), false, 6, 0, STILL);
        assertEquals(10, x(Part.RIGHT_ARM, 1.5, STILL), 1e-3f);
        assertEquals(1, mix.of(Part.RIGHT_ARM, 1.5, STILL).share());
        assertTrue(mix.of(Part.RIGHT_ARM, 1.2, STILL).share() < 1);
    }

    /** Several things in one tick, as when a dash cuts a guard: the second one does not forget the speed of the first. */
    @Test void whereABlowWasIsStillKnownAfterTheFeetChange() {
        Clip swing = new Clip(10, 4, Layer.UPPER, false, Map.of(Part.RIGHT_ARM, new Track(Mode.SET, List.of(
                new Keyframe(0, new PartPose(0, 0, 0, 0, 0, 0), Ease.LINEAR), new Keyframe(10, new PartPose(100, 0, 0, 0, 0, 0), Ease.LINEAR)))), Map.of());
        play(BodyHalf.FEET, GLIDE, 0, STILL);
        mix.stand(HandsShare.GLIDE, 0, STILL);
        play(BodyHalf.HANDS, swing, 10, STILL);
        float at13 = x(Part.RIGHT_ARM, 13, STILL);
        float at135 = x(Part.RIGHT_ARM, 13.5, STILL);
        mix.stop(BodyHalf.FEET, 14, STILL);
        mix.stand(HandsShare.GROUND, 15, STILL);
        assertTrue(mix.since() <= 13, "it can be asked for");
        assertEquals(at13, x(Part.RIGHT_ARM, 13, STILL), 1e-3f);
        assertEquals(at135, x(Part.RIGHT_ARM, 13.5, STILL), 1e-3f);
        assertEquals(x(Part.BODY, 13.99, STILL), x(Part.BODY, 14, STILL), 1.5f, "and nothing jumps at the change");
        mix.stand(HandsShare.WALL, 30, STILL);
        assertEquals(15, mix.since(), "what is long gone is forgotten");
    }
    @Test void twoChangesInTheSameTickAreOne() {
        Clip swing = new Clip(10, -1, Layer.UPPER, false, Map.of(Part.RIGHT_ARM, new Track(Mode.SET, List.of(
                new Keyframe(0, PartPose.ZERO, Ease.LINEAR), new Keyframe(10, new PartPose(300, 0, 0, 0, 0, 0), Ease.LINEAR)))), Map.of());
        play(BodyHalf.HANDS, swing, 0, STILL);
        mix.stand(HandsShare.WALL, 4, STILL);
        mix.stop(BodyHalf.HANDS, 4, STILL);
        play(BodyHalf.HANDS, GUARD, 4, STILL);
        float at = x(Part.RIGHT_ARM, 4, STILL);
        assertEquals(120, at, 0.01f);
        assertEquals(30, (x(Part.RIGHT_ARM, 4.01, STILL) - at) / 0.01f, 3);
    }

    /** At tick 4 the hips are at 240 degrees: 120 more and they are upright. On its back meanwhile, the body lies on the ground. */
    @Test void cutPastHalfATurnTheBodyFinishesIt() {
        Track over = new Track(Mode.ADD, List.of(new Keyframe(0, PartPose.ZERO, Ease.LINEAR),
                new Keyframe(6, new PartPose(360, 0, 0, 0, 0, 0), Ease.LINEAR)));
        Clip roll = new Clip(10, 6, Layer.FULL, false, Map.of(Part.ROOT, over), Map.of());
        Clip upright = new Clip(10, 4, Layer.FULL, false, Map.of(Part.ROOT, new Track(Mode.ADD, List.of(new Keyframe(0, PartPose.ZERO, Ease.LINEAR)))), Map.of());
        for (int cut : new int[] {2, 4}) {
            HalfMix body = new HalfMix();
            body.play(BodyHalf.FEET, new ClipPlayback(roll, 0, 6, 10, null), false, 1, 0, STILL);
            body.play(BodyHalf.HANDS, new ClipPlayback(upright, cut, 4, 10, null), false, 2, cut, STILL);
            assertEquals(cut == 2 ? 120 : -120, body.of(Part.ROOT, cut, STILL).add().rotX(), 0.01f);
            assertEquals(0, body.of(Part.ROOT, cut, STILL).add().offY(), 0.01f);
        }
        mix.play(BodyHalf.FEET, new ClipPlayback(roll, 0, 6, 10, null), false, 1, 0, STILL);
        mix.stand(HandsShare.ROLL, 0, STILL);
        mix.stop(BodyHalf.FEET, 4, STILL);
        assertTrue(mix.of(Part.ROOT, 7, STILL).add().rotX() < 0, "stopped, it does too");
    }

    @Test void aStepSaysAtOnceHowItHoldsTheBody() {
        play(BodyHalf.HANDS, SLASH, 0, WALKING);
        mix.play(BodyHalf.FEET, new ClipPlayback(DASH, 2, 6, 12, null), false, 1.5f, HandsShare.DASH, 2, WALKING);
        assertEquals(HandsShare.DASH, mix.share());
        assertEquals(50, x(Part.LEFT_ARM, 3.5, WALKING), 1e-3f, "as fast as the dash");
        mix.tick(HandsShare.GROUND, 14, WALKING);
        assertEquals(HandsShare.GROUND, mix.share());
        assertEquals(2, mix.since(), "what the dash did is still known");
        assertTrue(mix.playing(BodyHalf.FEET).isEmpty());
    }

    @Test void anImpactHoldsTheHandsAndNotTheFeet() {
        Track along = new Track(Mode.SET, List.of(new Keyframe(0, PartPose.ZERO, Ease.LINEAR),
                new Keyframe(10, new PartPose(100, 0, 0, 0, 0, 0), Ease.LINEAR)));
        Clip blow = new Clip(10, 4, Layer.UPPER, false, Map.of(Part.RIGHT_ARM, along), Map.of());
        Clip run = new Clip(10, -1, Layer.FULL, false, Map.of(Part.RIGHT_LEG, along), Map.of());
        play(BodyHalf.FEET, run, 0, WALKING);
        play(BodyHalf.HANDS, blow, 0, WALKING);
        mix.hold(3, 2);
        assertEquals(35, x(Part.RIGHT_ARM, 3.5, WALKING), 0.01f, "not before the contact");
        mix.hold(4, 2);
        assertEquals(41, x(Part.RIGHT_ARM, 5, WALKING), 0.01f);
        assertEquals(50, x(Part.RIGHT_LEG, 5, WALKING), 0.01f);
    }

    @ParameterizedTest @EnumSource
    void everyPartBelongsToOneHalfWithItsMirror(Part part) {
        assertEquals(BodyHalf.of(part), BodyHalf.of(part.mirror()));
    }

    @Test void theLengthsAreThoseOfTheDesign() {
        assertEquals(List.of(2f, 1.5f, 1.5f, 1.5f, 4f, 1f, 6f, 3f), java.util.Arrays.stream(Blend.values()).map(Blend::ticks).toList());
        assertEquals(2, Blend.STRIKE.ticks(SLASH));
        assertEquals(2.5f, Blend.STRIKE.ticks(new Clip(10, 3, Layer.FULL, false, 0, 2.5f, Map.of(), Map.of())));
    }

    @Test void inFirstPersonAHandGoesFromOneClipToTheNext() {
        Track low = new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(20, 0, 0, 0, 0, 0), Ease.LINEAR)));
        Track high = new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(-30, 0, 0, 0, 0, 0), Ease.LINEAR)));
        Clip one = new Clip(10, -1, Layer.UPPER, true, Map.of(), Map.of(FpPart.RIGHT_ARM, low));
        Clip two = new Clip(10, 4, Layer.UPPER, false, Map.of(), Map.of(FpPart.RIGHT_ARM, high, FpPart.LEFT_ARM, low));
        HandView view = new HandView();
        view.play(new ClipPlayback(one, 0, -1, 10, null), 1, 0);
        assertEquals(0, view.of(FpPart.RIGHT_ARM, 0).share());
        assertEquals(20, view.ofSecond(FpPart.RIGHT_ARM, 1).add().rotX(), 1e-3f);
        view.play(new ClipPlayback(two, 5, 4, 10, null), 2, 5);
        assertEquals(20, view.of(FpPart.RIGHT_ARM, 5).add().rotX(), 1e-3f);
        assertEquals(-5, view.of(FpPart.RIGHT_ARM, 6).add().rotX(), 1e-3f);
        assertEquals(20, view.ofSecond(FpPart.RIGHT_ARM, 7).add().rotX(), 1e-3f);
        view.tick(15, false);
        assertTrue(view.playing().isEmpty());
        assertEquals(-30, view.of(FpPart.RIGHT_ARM, 15).add().rotX(), 1e-3f);
        assertTrue(view.still(21) && view.of(FpPart.RIGHT_ARM, 21).nothing());
        ClipPlayback cut = new ClipPlayback(two, 30, 4, 10, null);
        view.play(cut, 2, 30);
        cut.stop(33);
        view.rest(33);
        assertTrue(view.still(36) && !view.still(35.9), "what is cut goes sooner");
    }
}
