package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.anim.client.HandModel;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.HandPose;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.ConvergenceTuning;
import dev.doomforge.sorcery.core.Spell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The light each spell leaves in the hand that casts it, in first person. */
final class HandLights {
    private static final int GREEN = 0x3DDC84;
    private static final int DEEP_GREEN = 0x0B5A34;
    private static final int VIOLET = 0xB45CFF;
    /** Violet light turns pink on skin; this one stays violet. */
    private static final int INDIGO = 0x5A2CFF;
    private static final int PALE = 0xDCEBFF;
    private static final int WHITE = 0xFFFFFF;
    private static final FpPart[] FINGERS = {FpPart.THUMB, FpPart.INDEX, FpPart.MIDDLE, FpPart.RING, FpPart.PINKY};

    /** Ticks before the fusion in which both lights run into each other. */
    private static final float APPROACH = 3;
    /** Sizes in blocks, in the hand. */
    private static final float SPARK = 0.022F;
    private static final float SPHERE_BORN = 0.03F;
    private static final float SPHERE_FULL = 0.085F;
    /** Blocks by which a light stands in front of its place, or its flat disc would cut through a finger. */
    private static final float IN_FRONT = 0.04F;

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
        } else if (clip.equals(SpellClips.cast(Spell.ARCANE_EDGE))) {
            wipe();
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
            spark(new Vector3f(index).lerp(center, meet * meet), ConvergenceLook.BLUE, grown(ticks - 2));
            spark(new Vector3f(middle).lerp(center, meet * meet), ConvergenceLook.RED, grown(ticks - fuse / 2 - 1.5F));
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
            halo(new Vector3f(), 0xFFE8FF, 0.1F + 0.12F * (1 - birth), birth);
        }
        float open = 1 - (1 - power) * (1 - power);
        ConvergenceLook.orb(poses, buffers, radius, open, Math.round(2 * power), ticks, shown);
        // The strength it holds back jumps to the fingers now and then.
        long beat = whole / 2;
        if (power > 0.2F && beat % 3 != 0) {
            Vector3f to = (beat % 2 == 0 ? index : middle).sub(center);
            lightning(new Vector3f(radius * (beat % 2 == 0 ? 1 : -1), 0, 0), to, 0.005F, power, beat);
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
                lightning(tip(FINGERS[i]), tip(FINGERS[i + 1]), 0.007F, strength, beat * 31 + i);
            }
        }
        for (FpPart finger : FINGERS) {
            halo(tip(finger), VIOLET, 0.03F, 0.5F * strength);
        }
    }

    /** A pale light on two joined fingers that breathes slowly. */
    private void shimmer() {
        float breath = 0.55F + 0.2F * Mth.sin(ticks * 0.13F);
        Vector3f center = above(tip(FpPart.INDEX), tip(FpPart.MIDDLE), 0.015F);
        halo(center, PALE, 0.09F, breath * grown(ticks - 2));
        halo(center, PALE, 0.02F + 0.006F * Mth.sin(ticks * 0.37F), 0.8F * grown(ticks - 2));
    }

    /** A small green sphere that fills the cupped hand. */
    private void boltCharge() {
        int whole = (int) ticks;
        LocalPlayer player = Minecraft.getInstance().player;
        // It stops growing where the essence does not pay for more, as the bolt does.
        int most = player == null ? 0 : Math.max(0, BoltMath.maxAffordableCharge(
                SorceryAttachments.state(player).essence(), ServerConfig.sorcery()));
        float charge = Mth.lerp(ticks - whole, BoltMath.chargeFraction(Math.min(whole, most), ServerConfig.sorcery()),
                BoltMath.chargeFraction(Math.min(whole + 1, most), ServerConfig.sorcery()));
        float radius = 0.012F + 0.038F * charge;
        poses.pushPose();
        HandModel.toPalm(poses, hand, left);
        poses.translate(0, 0.07F, -0.09F - radius);
        EnergyShapes.halo(poses, buffers, GREEN, radius * 2.6F, 0.55F * shown);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.BODY, DEEP_GREEN, radius, 0.92F * shown, 0.75F * shown);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.GLOW, GREEN, radius, 0.15F * shown, shown);
        EnergyShapes.halo(poses, buffers, WHITE, radius * 0.6F * (1 + 0.1F * Mth.sin(ticks * 0.9F)), 0.9F * shown);
        EnergyShapes.corona(poses, buffers, GREEN, radius, radius * 0.22F, 0.8F * shown);
        poses.popPose();
    }

    /** Two joined fingers give their light to the blade they run along, and go out at its point. */
    private void wipe() {
        float strength = Mth.clamp(ticks / 2, 0, 1) * Mth.clamp((11 - ticks) / 4, 0, 1);
        if (strength > 0) {
            Vector3f fingers = above(tip(FpPart.INDEX), tip(FpPart.MIDDLE), 0.01F);
            halo(fingers, GREEN, 0.14F, 0.7F * strength);
            halo(fingers, WHITE, 0.035F, strength);
        }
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
        halo(new Vector3f(), color, 0.3F + 0.2F * age, (1 - age) * (1 - age));
        poses.popPose();
    }

    private void spark(Vector3f at, int color, float strength) {
        if (strength <= 0) {
            return;
        }
        float flicker = 1 + 0.12F * Mth.sin(ticks * 2.3F) * Mth.sin(ticks * 1.1F);
        halo(at, color, SPARK * 4.2F * flicker, strength);
        halo(at, color, SPARK * 2 * flicker, strength);
        halo(at, WHITE, SPARK * strength, strength);
    }

    /** A round light a little in front of a point of the pose, towards the eyes. */
    private void halo(Vector3f at, int color, float radius, float strength) {
        poses.pushPose();
        poses.translate(at.x, at.y, at.z);
        Vector3f centre = poses.last().pose().transformPosition(new Vector3f());
        float distance = centre.length();
        poses.last().pose().translateLocal(centre.mul(-Math.min(IN_FRONT / distance, 0.5F)));
        EnergyShapes.halo(poses, buffers, color, radius, strength * shown);
        poses.popPose();
    }

    private void lightning(Vector3f from, Vector3f to, float width, float strength, long seed) {
        EnergyShapes.lightning(poses, buffers, VIOLET, new Vec3(from), new Vec3(to), width, from.distance(to) * 0.15F,
                strength * shown, ConvergenceLook.seed(seed, 0));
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
