package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.anim.client.HandModel;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.HandPose;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.ConvergenceTuning;
import dev.doomforge.sorcery.core.Spell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The light each spell leaves in the hand that casts it, in first person. */
final class HandLights {
    private static final int GREEN = 0xFF3DDC84;
    private static final int DEEP_GREEN = 0xFF0B5A34;
    private static final int BLUE = 0xFF2F7BFF;
    private static final int RED = 0xFFFF3048;
    private static final int VIOLET = 0xFFB45CFF;
    /** Violet light turns pink on skin; this one stays violet. */
    private static final int INDIGO = 0xFF8038FF;
    private static final int DEEP_VIOLET = 0xFF3A0A78;
    private static final int PALE = 0xFFDCEBFF;
    private static final FpPart[] FINGERS = {FpPart.THUMB, FpPart.INDEX, FpPart.MIDDLE, FpPart.RING, FpPart.PINKY};

    /** Ticks before the fusion in which both lights run into each other. */
    private static final float APPROACH = 3;
    /** Sizes in blocks, in the hand. */
    private static final float SPARK = 0.022F;
    private static final float SPHERE_BORN = 0.03F;
    private static final float SPHERE_FULL = 0.085F;

    private final PoseStack poses;
    private final MultiBufferSource buffers;
    private final HandPose hand;
    private final boolean left;
    private final float ticks;
    private final float shown;

    /**
     * @param poses at the wrist of the hand
     * @param ticks since the gesture began
     * @param shown how much of the hand is in view, from 0 to 1: its lights come and go with it
     */
    HandLights(PoseStack poses, MultiBufferSource buffers, HandPose hand, boolean left, float ticks, float shown) {
        this.poses = poses;
        this.buffers = buffers;
        this.hand = hand;
        this.left = left;
        this.ticks = ticks;
        this.shown = shown;
    }

    void draw(String clip) {
        if (clip.equals(SpellClips.charge(Spell.CONVERGENCE))) {
            convergence(ServerConfig.sorcery().convergence());
        } else if (clip.equals(SpellClips.cast(Spell.CONVERGENCE))) {
            aftermath();
        } else if (clip.equals(SpellClips.charge(Spell.FARNESS))) {
            shimmer();
        } else if (clip.equals(SpellClips.charge(Spell.BOLT))) {
            boltCharge();
        } else if (clip.equals(SpellClips.cast(Spell.BOLT))) {
            flash(GREEN, 0.5F, 5);
        } else if (clip.equals(SpellClips.cast(Spell.REPULSION))) {
            flash(GREEN, 1.5F, 5);
        } else if (clip.equals(SpellClips.cast(Spell.FARNESS))) {
            flash(PALE, 0, 5);
        }
    }

    /** Blue on one finger, red on the other; they meet and become the sphere, which grows inside its ring. */
    private void convergence(ConvergenceTuning t) {
        Vector3f index = tip(FpPart.INDEX);
        Vector3f middle = tip(FpPart.MIDDLE);
        float fuse = t.fuseTicks();
        if (ticks < fuse) {
            float meet = Mth.clamp((ticks - fuse + APPROACH) / APPROACH, 0.0F, 1.0F);
            Vector3f center = above(index, middle, SPHERE_BORN);
            spark(new Vector3f(index).lerp(center, meet * meet), BLUE, grown(ticks - 2));
            spark(new Vector3f(middle).lerp(center, meet * meet), RED, grown(ticks - fuse / 2 - 1.5F));
            return;
        }
        int whole = (int) ticks;
        float power = Mth.lerp(ticks - whole, ConvergenceMath.power(whole, t), ConvergenceMath.power(whole + 1, t));
        float radius = Mth.lerp(power, SPHERE_BORN, SPHERE_FULL) * (1 + 0.03F * Mth.sin(ticks * 0.9F));
        poses.pushPose();
        Vector3f center = above(index, middle, radius);
        poses.translate(center.x, center.y, center.z);
        float birth = 1 - (ticks - fuse) / 5;
        if (birth > 0) {
            EnergyShapes.glow(poses, buffers, light(0xFFFFE8FF, birth), 0.1F + 0.12F * (1 - birth));
        }
        EnergyShapes.sphere(poses, buffers, light(DEEP_VIOLET, 1), light(VIOLET, 1), radius, ticks);
        poses.pushPose();
        poses.mulPose(Axis.ZP.rotationDegrees((left ? -1 : 1) * (18 + 4 * Mth.sin(ticks * 0.11F))));
        poses.mulPose(Axis.XP.rotationDegrees(68 + 5 * Mth.sin(ticks * 0.17F)));
        float open = 1 - (1 - power) * (1 - power);
        EnergyShapes.ring(poses, buffers, light(VIOLET, power), radius * (1 + 0.95F * open), 0.009F);
        poses.popPose();
        // The strength it holds back jumps to the fingers now and then.
        long beat = whole / 2;
        if (power > 0.2F && beat % 3 != 0) {
            Vector3f to = (beat % 2 == 0 ? index : middle).sub(center);
            EnergyShapes.arc(poses, buffers, light(VIOLET, power), new Vector3f(radius * (beat % 2 == 0 ? 1 : -1), 0, 0),
                    to, 0.005F, beat);
        }
        poses.popPose();
    }

    /** Lightning runs through the open hand for a moment after the sphere has left. */
    private void aftermath() {
        flash(INDIGO, 0, 6);
        float strength = 1 - ticks / 13;
        if (strength <= 0) {
            return;
        }
        long beat = (long) (ticks / 1.5F);
        for (int i = 0; i < FINGERS.length - 1; i++) {
            // Each pair of neighbours flickers in its own time.
            if ((beat * 7 + i * 5) % 4 < 2) {
                EnergyShapes.arc(poses, buffers, light(VIOLET, strength), tip(FINGERS[i]), tip(FINGERS[i + 1]),
                        0.007F, beat * 31 + i);
            }
        }
        for (FpPart finger : FINGERS) {
            glow(tip(finger), light(VIOLET, 0.5F * strength), 0.03F);
        }
    }

    /** A pale light on two joined fingers that breathes slowly. */
    private void shimmer() {
        float breath = 0.55F + 0.2F * Mth.sin(ticks * 0.13F);
        Vector3f center = above(tip(FpPart.INDEX), tip(FpPart.MIDDLE), 0.015F);
        glow(center, light(PALE, breath * grown(ticks - 2)), 0.09F);
        glow(center, light(PALE, 0.8F * grown(ticks - 2)), 0.02F + 0.006F * Mth.sin(ticks * 0.37F));
    }

    /** A small green sphere that fills the cupped hand. */
    private void boltCharge() {
        int whole = (int) ticks;
        float charge = Mth.lerp(ticks - whole, BoltMath.chargeFraction(whole, ServerConfig.sorcery()),
                BoltMath.chargeFraction(whole + 1, ServerConfig.sorcery()));
        float radius = 0.012F + 0.038F * charge;
        poses.pushPose();
        HandModel.toPalm(poses, hand, left);
        poses.translate(0, 0.07F, -0.09F - radius);
        EnergyShapes.sphere(poses, buffers, light(DEEP_GREEN, 1), light(GREEN, 1), radius, ticks);
        poses.popPose();
    }

    /** A burst of light before the palm; from behind the hand it shows as a halo around it. */
    private void flash(int color, float start, float length) {
        float age = (ticks - start) / length;
        if (age < 0 || age >= 1) {
            return;
        }
        poses.pushPose();
        HandModel.toPalm(poses, hand, left);
        poses.translate(0, 0.05F, -0.14F);
        EnergyShapes.glow(poses, buffers, light(color, (1 - age) * (1 - age)), 0.3F + 0.2F * age);
        poses.popPose();
    }

    private void spark(Vector3f at, int color, float strength) {
        if (strength <= 0) {
            return;
        }
        float flicker = 1 + 0.12F * Mth.sin(ticks * 2.3F) * Mth.sin(ticks * 1.1F);
        glow(at, light(color, strength), SPARK * 4.2F * flicker);
        glow(at, light(color, strength), SPARK * 2 * flicker);
        glow(at, light(0xFFFFFFFF, strength), SPARK * strength);
    }

    private void glow(Vector3f at, int color, float radius) {
        poses.pushPose();
        poses.translate(at.x, at.y, at.z);
        EnergyShapes.glow(poses, buffers, color, radius);
        poses.popPose();
    }

    private int light(int color, float strength) {
        return EnergyShapes.fade(color, strength * shown);
    }

    /** From 0 to 1 in the four ticks after it starts. */
    private static float grown(float since) {
        return Mth.clamp(since / 4, 0.0F, 1.0F);
    }

    /** The end of a finger, from the wrist. */
    private Vector3f tip(FpPart finger) {
        PoseStack from = new PoseStack();
        HandModel.toTip(from, hand, finger, left);
        return new Matrix4f(from.last().pose()).transformPosition(new Vector3f());
    }

    /** Resting on both fingertips, away from the wrist. */
    private static Vector3f above(Vector3f a, Vector3f b, float radius) {
        return new Vector3f(a).lerp(b, 0.5F).add(0, radius * 1.1F, 0);
    }
}
