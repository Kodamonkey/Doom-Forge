package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.anim.client.LayeredBody.Bearing;
import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.HandsShare;
import dev.doomforge.anim.core.Joint;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.twinblades.TwinBladesClips;
import dev.doomforge.twinblades.core.BladeReach;
import org.junit.jupiter.api.Test;

/** What each half of a body plays, and for how long, with the shipped clips. */
class LayeredBodyTest {
    private static final Bearing RUNNING = new Bearing(false, Stance.NONE, 1, false);
    private static final String GUARD = "doomforge:guard_normal";
    private static final String BOLT = SpellClips.charge(Spell.BOLT);

    private final LayeredBody body = new LayeredBody();

    private void play(String id, boolean offHand, double now) {
        try {
            Clip clip = SwordClipsTest.clip(id);
            body.play(id, clip, clip.contactTick(), clip.lengthTicks(), offHand, RUNNING, now);
        } catch (Exception e) {
            throw new AssertionError(id, e);
        }
    }

    private void ticks(int from, int to) {
        for (int now = from; now <= to; now++) body.tick(RUNNING, now);
    }

    private String hands() {
        return body.foremost().filter(p -> body.feet().filter(p::equals).isEmpty()).map(Playing::id).orElse("none");
    }

    private String feet() { return body.feet().map(Playing::id).orElse("none"); }

    @Test void aBlowInADashLeavesTheDashInTheFeet() {
        play(MobilityClips.DASH_LEFT, false, 0);
        assertEquals(HandsShare.DASH, body.mix().share());
        play(CombatClips.DASH_HIT, false, 3);
        ticks(3, 5);
        assertEquals(MobilityClips.DASH_LEFT, feet());
        assertEquals(CombatClips.DASH_HIT, hands());
        assertEquals(CombatClips.DASH_HIT, body.weapon().orElseThrow().id());
        ticks(6, 12);
        assertEquals("none", feet(), "each one ends at its time");
        assertEquals(HandsShare.GROUND, body.mix().share());
        assertEquals(CombatClips.DASH_HIT, hands());
        ticks(13, 14);
        assertEquals("none", hands());
        assertFalse(body.over(15));
        assertTrue(body.over(21));
    }

    @Test void aGuardGoesOnThroughADash() {
        play(GUARD, false, 0);
        play(MobilityClips.DASH_BACK, false, 4);
        ticks(4, 20);
        assertEquals(GUARD, hands());
        assertEquals("none", feet());
    }

    /** As today: a short spell cuts a held one, which goes on after it as far along as if nothing had happened. */
    @Test void aHeldSpellComesBackAfterAShortOne() {
        play(BOLT, true, 0);
        play(SpellClips.cast(Spell.AEGIS), true, 5);
        assertEquals(BOLT, body.waiting().orElseThrow().id());
        int length = body.gesture().orElseThrow().clip().clip().lengthTicks();
        ticks(5, 5 + length);
        assertEquals(BOLT, hands());
        assertTrue(body.waiting().isEmpty());
        assertEquals(5 + length, body.gesture().orElseThrow().clip().elapsedTicks(5 + length), 0.01);
        play(SpellClips.cast(Spell.BOLT), true, 40);
        assertTrue(body.waiting().isEmpty(), "it left the hand");
    }

    @Test void nothingComesBackAfterABlowOrIfItEnded() {
        play(BOLT, true, 0);
        play(CombatClips.hit(0), false, 5);
        assertTrue(body.waiting().isEmpty());
        play(GUARD, false, 20);
        play(SpellClips.cast(Spell.AEGIS), true, 22);
        assertEquals(GUARD, body.weapon().orElseThrow().id(), "the other hand casts in front of a raised guard");
        body.stop(GUARD, RUNNING, 23);
        assertTrue(body.waiting().isEmpty());
        assertTrue(body.weapon().isEmpty());
    }

    @Test void aPlungeNeedsTheWholeBody() {
        play(GUARD, false, 0);
        play(CombatClips.PLUNGE, false, 5);
        assertEquals("none", hands());
        assertEquals(CombatClips.PLUNGE, feet());
        assertEquals(CombatClips.PLUNGE, body.weapon().orElseThrow().id());
    }

    /** With the new core a bolt may be held through one: it still is in the hand on landing, and its hand has to be there. */
    @Test void aHeldSpellComesBackAfterAPlunge() {
        play(BOLT, true, 0);
        play(CombatClips.PLUNGE, false, 5);
        ticks(5, 12);
        assertEquals("none", hands(), "not before the ground");
        assertEquals(CombatClips.PLUNGE, body.weapon().orElseThrow().id());
        assertEquals(BOLT, body.gesture().orElseThrow().id(), "the player goes on seeing it");
        body.stop(CombatClips.PLUNGE, RUNNING, 13);
        play(CombatClips.PLUNGE_LANDING, false, 13);
        ticks(13, 27);
        assertEquals("none", hands());
        ticks(28, 28);
        assertEquals(BOLT, hands());
        double late = body.mix().of(Part.LEFT_ARM, 32, 0).set().from(body.mix().of(Part.LEFT_ARM, 29.75, 0).set());
        assertTrue(late > 5, "the hand goes back to it without haste: " + late);
    }

    /** The player may strike before the getting up has been drawn to its end: their own view shows the blow too. */
    @Test void aBlowOverTheLandingHasTheWeapon() {
        play(BOLT, true, 0);
        play(CombatClips.PLUNGE, false, 5);
        body.stop(CombatClips.PLUNGE, RUNNING, 13);
        play(CombatClips.PLUNGE_LANDING, false, 13);
        ticks(13, 22);
        play(CombatClips.hit(0), false, 23);
        assertEquals(CombatClips.PLUNGE_LANDING, feet());
        assertEquals(CombatClips.hit(0), body.weapon().orElseThrow().id());
    }

    /** The guard goes down for it, and says so: only then is it forgotten. */
    @Test void aGuardBehindAPlungeDoesNotHoldTheWeapon() {
        play(GUARD, false, 0);
        play(CombatClips.PLUNGE, false, 5);
        ticks(5, 6);
        assertEquals(CombatClips.PLUNGE, body.weapon().orElseThrow().id());
        body.stop(GUARD, RUNNING, 7);
        body.stop(CombatClips.PLUNGE, RUNNING, 8);
        ticks(8, 9);
        assertEquals("none", hands());
    }

    @Test void curledUpInARollTheWeaponGoesWithIt() {
        play(GUARD, false, 0);
        play(MobilityClips.ROLL_FORWARD, false, 5);
        assertEquals(MobilityClips.ROLL_FORWARD, body.weapon().orElseThrow().id());
        ticks(5, 7);
        assertEquals(GUARD, body.weapon().orElseThrow().id());
    }

    @Test void aStanceAndASeatSayHowMuchTheHandsHave() {
        play(CombatClips.hit(0), false, 0);
        body.tick(new Bearing(false, Stance.WALL_LEFT, 1, false), 1);
        assertEquals(HandsShare.WALL, body.mix().share());
        play(MobilityClips.GLIDE, false, 1);
        assertEquals(HandsShare.GLIDE, body.mix().share());
        body.tick(new Bearing(true, Stance.NONE, 0, false), 2);
        assertEquals(HandsShare.CARRIED, body.mix().share());
    }

    /** The light behind the blades is worked out from the same body that is drawn. */
    @Test void theBladesAreWhereTheirClipSaysOnceItIsAlone() {
        String id = TwinBladesClips.twin(0);
        Bearing still = new Bearing(false, Stance.NONE, 0, false);
        for (boolean leftHanded : new boolean[] {false, true}) {
            LayeredBody alone = new LayeredBody();
            Clip clip;
            try {
                clip = SwordClipsTest.clip(id);
            } catch (Exception e) {
                throw new AssertionError(e);
            }
            alone.play(id, clip, clip.contactTick(), clip.lengthTicks(), false, new Bearing(false, still.stance(), 0, leftHanded), 0);
            for (boolean left : new boolean[] {false, true}) {
                double[] drawn = BladeReach.pose(clip, left, 3, 0.7);
                double[] gives = shoulder(clip, left, 3);
                for (int i = 0; i < 3; i++) drawn[i] += gives[i];
                double[] seen = BladeReach.at(alone.mix(), left != leftHanded, 3, 0, 0.7);
                assertEquals(drawn[0] * (leftHanded ? -1 : 1), seen[0], 0.02);
                assertEquals(drawn[1], seen[1], 0.02);
                assertEquals(drawn[2], seen[2], 0.02);
            }
            assertTrue(alone.mix().playing(dev.doomforge.anim.core.BodyHalf.HANDS).orElseThrow().clip().parts().containsKey(Part.LEFT_ITEM));
        }
    }

    /** What it gives, as the torso and the hips leave it. */
    private static double[] shoulder(Clip clip, boolean left, float tick) {
        double[] v = Joint.shoulder(turn(clip, left ? Part.LEFT_ARM : Part.RIGHT_ARM, tick));
        for (Part part : new Part[] {Part.BODY, Part.ROOT}) v = turn(clip, part, tick).apply(v[0], v[1], v[2]);
        return v;
    }

    private static Rot turn(Clip clip, Part part, float tick) {
        PartPose p = ClipSampler.sample(clip.parts().get(part), tick);
        return Rot.ofDegrees(p.rotX(), p.rotY(), p.rotZ());
    }

    @Test void howItWaitsIsNobodysGesture() throws Exception {
        LayeredBody alone = new LayeredBody();
        alone.rest(CombatClips.READY, SwordClipsTest.clip(CombatClips.READY), Bearing.NONE, 0);
        assertTrue(alone.handsFree() && alone.foremost().isEmpty() && alone.weapon().isEmpty());
        assertFalse(alone.over(20));
        assertTrue(alone.sinceStrike(0) > 1000);
        Clip cut = SwordClipsTest.clip(CombatClips.cut(0));
        alone.play(CombatClips.cut(0), cut, 3, 8, false, Bearing.NONE, 20);
        assertEquals(5, alone.sinceStrike(25));
        alone.rest(null, null, Bearing.NONE, 40);
        alone.tick(Bearing.NONE, 40);
        assertTrue(alone.over(50));
    }

    @Test void aStepToTheLeftIsInAMirrorOneToTheRight() {
        assertEquals(MobilityClips.DASH_RIGHT, MobilityClips.inAMirror(MobilityClips.DASH_LEFT));
        assertEquals(MobilityClips.ROLL_LEFT, MobilityClips.inAMirror(MobilityClips.ROLL_RIGHT));
        assertEquals(MobilityClips.WALL_JUMP_RIGHT, MobilityClips.inAMirror(MobilityClips.WALL_JUMP_LEFT));
        assertEquals(MobilityClips.DASH_BACK, MobilityClips.inAMirror(MobilityClips.DASH_BACK));
        assertEquals(CombatClips.hit(0), MobilityClips.inAMirror(CombatClips.hit(0)));
    }
}
