package dev.doomforge.twinblades.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.FirstPersonCombat;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.client.WeaponMoves;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.HalfMix;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.client.SecondDagger;
import dev.doomforge.sorcery.client.EnergyQueue;
import dev.doomforge.sorcery.client.EnergyShapes;
import dev.doomforge.twinblades.core.BladeCuts;
import dev.doomforge.twinblades.core.BladeReach;
import java.util.function.BiFunction;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The thin violet light that two blades leave behind in the clips of the twin blades branch, and the fainter gleam of steel of
 * any other weapon in its blows, on any player and in this one's own view. It is worked out from the clip and not from what was
 * drawn before, so it is the same arc at any number of images per second, and nobody has to ask for it: whoever plays one of
 * those clips with a weapon that cuts has it.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class BladeTrail {
    private static final int PIECES = 20;
    /** Times that its edges are smoothed: a wrist that turns over would fold it. */
    private static final int SMOOTHED = 4;
    private static final int STEEL = 0xDDE7EF;
    private static final Look VIOLET = new Look(1.7, 0.54F, 0.745F, TwinBladesLights.LILAC, 0.75F, TwinBladesLights.VIOLET, 0.4F);
    private static final Look BLADE = new Look(2, 0.7F, 0.9F, STEEL, 0.5F, STEEL, 0.12F);
    /** The blade of a light weapon is short of its picture. */
    private static final Look SHORT_BLADE = new Look(2, 0.58F, 0.74F, STEEL, 0.5F, STEEL, 0.12F);

    /**
     * @param lasts how long it lasts in the air, in ticks
     * @param inner its edges, on the way from the grip of the weapon's picture, 0, to its point, 1
     * @param body  the colour that covers what is behind, with its strength; {@code glow} adds light to it
     */
    private record Look(double lasts, float inner, float outer, int body, float covers, int glow, float shines) {
        static Look of(String clip, ItemStack weapon) {
            return BladeCuts.known(clip) ? VIOLET : CombatWeapons.kind(weapon) == WeaponKind.LIGHT ? SHORT_BLADE : BLADE;
        }
    }

    private BladeTrail() {
    }

    /** The two edges of the surface at some moment. */
    private interface Edges extends BiFunction<Double, Float, Vector3f> {}

    /** @param since where the blade was before this moment is not known any more */
    private static void draw(MultiBufferSource buffers, String name, Look look, ClipPlayback clip, boolean left, double now, double since,
            Edges edges) {
        Vector3f[] inner = new Vector3f[PIECES + 1];
        Vector3f[] outer = new Vector3f[PIECES + 1];
        float[] strength = new float[PIECES + 1];
        boolean any = false;
        for (int i = 0; i <= PIECES; i++) {
            double age = look.lasts * i / PIECES;
            float fresh = (float) (1 - age / look.lasts);
            strength[i] = (BladeCuts.isPlain(name) ? BladeCuts.plain(name, clip, now, age)
                    : ServerConfig.newCore() ? BladeCuts.strength(name, clip, left, now, age)
                    : BladeCuts.strength(name, left, clip.drawnTick(now - age))) * fresh;
            any |= strength[i] > 0;
        }
        if (!any) {
            return;
        }
        for (int i = 0; i <= PIECES; i++) {
            double then = Math.max(since, now - look.lasts * i / PIECES);
            outer[i] = edges.apply(then, look.outer);
            // It gets thinner as it ages.
            inner[i] = edges.apply(then, look.inner).lerp(outer[i], 0.75F * i / PIECES);
        }
        smooth(inner);
        smooth(outer);
        EnergyShapes.ribbon(buffers, EnergyShapes.BODY, look.body, inner, outer, scaled(strength, look.covers));
        EnergyShapes.ribbon(buffers, EnergyShapes.GLOW, look.glow, inner, outer, scaled(strength, look.shines));
    }

    /** Each point goes towards the middle of its neighbours; the first one stays on the blade. */
    private static void smooth(Vector3f[] line) {
        for (int pass = 0; pass < SMOOTHED; pass++) {
            Vector3f before = new Vector3f(line[0]);
            for (int i = 1; i + 1 < line.length; i++) {
                Vector3f was = new Vector3f(line[i]);
                line[i].mul(2).add(before).add(line[i + 1]).div(4);
                before = was;
            }
        }
    }

    private static float[] scaled(float[] strength, float by) {
        float[] out = new float[strength.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = strength[i] * by;
        }
        return out;
    }

    /** The file name of the clip if this weapon leaves a trail in it, or null. */
    @Nullable
    private static String name(String id, ItemStack weapon) {
        String name = id.startsWith(DoomForge.MOD_ID + ":") ? id.substring(DoomForge.MOD_ID.length() + 1) : "";
        return BladeCuts.leaves(name, CombatWeapons.isComboWeapon(weapon), CombatWeapons.kind(weapon)) ? name : null;
    }

    /**
     * After the weapon and its arm were drawn in first person.
     *
     * @param poses as it comes from the event
     */
    public static void inOwnHand(AbstractClientPlayer player, ItemStack stack, boolean right, boolean second,
            WeaponMoves moves, PoseStack poses, MultiBufferSource buffers, double now) {
        ClipPlayback clip = moves == null ? null : moves.clip();
        String name = PlayerAnimations.get(player.getId()).filter(p -> p.clip() == clip).map(p -> name(p.id(), stack)).orElse(null);
        if (name == null) {
            return;
        }
        if (buffers instanceof MultiBufferSource.BufferSource source) {
            source.endBatch(); // The weapon first: drawn after its trail it would cover it.
        }
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, player.getId());
        draw(buffers, name, Look.of(name, stack), clip, second, now, moves.since(), (then, along) -> {
            poses.pushPose();
            FirstPersonCombat.follow(poses, moves, right, then);
            ClientHooks.handleCameraTransforms(poses, model, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                    : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !right);
            Vector3f at = poses.last().pose().transformPosition(new Vector3f(along - 0.5F, along - 0.5F, 0));
            poses.popPose();
            return at;
        });
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new OnBody(renderer));
            }
        }
    }

    /** Where the model of a weapon puts a point of its picture in the hand, in pixels: a large one does not hold it as a sword. */
    private static double[] held(AbstractClientPlayer player, ItemStack weapon, float along) {
        PoseStack hand = new PoseStack();
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(weapon, player.level(), player, player.getId());
        ClientHooks.handleCameraTransforms(hand, model, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false);
        Vector3f at = hand.last().pose().transformPosition(new Vector3f(along - 0.5F, along - 0.5F, 0)).mul(16);
        return new double[] {at.x, at.y, at.z};
    }

    /** Seen from outside. */
    private static final class OnBody extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        OnBody(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
            PlayerAnimations.Playing playing = PlayerAnimations.get(player.getId()).orElse(null);
            ItemStack weapon = player.getMainHandItem();
            String name = playing == null || player.isInvisible() ? null : name(playing.id(), weapon);
            if (name == null) {
                return;
            }
            ClipPlayback clip = playing.clip();
            // Clips are drawn for right-handed players.
            boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
            int mirror = leftHanded ? -1 : 1;
            double now = AnimClock.ticks() + (double) partialTick;
            float hips = clip.legShare(now, Math.min(1, limbSwingAmount));
            HalfMix mix = PlayerAnimations.mix(player.getId()).orElse(null);
            float walk = PlayerAnimations.walk(player, partialTick);
            Look look = Look.of(name, weapon);
            // In the blows of any weapon the other arm only keeps the balance.
            boolean both = look == VIOLET && SecondDagger.drawn(player);
            double[] inner = look == VIOLET ? BladeReach.held(look.inner) : held(player, weapon, look.inner);
            double[] outer = look == VIOLET ? BladeReach.held(look.outer) : held(player, weapon, look.outer);
            EnergyQueue.draw(poses, buffers, (at, out) -> {
                Matrix4f pose = at.last().pose();
                for (boolean left : both ? new boolean[] {false, true} : new boolean[] {false}) {
                    if (mix != null) {
                        draw(out, name, look, clip, left, now, mix.since(), (then, along) -> {
                            double[] v = BladeReach.at(mix, left != leftHanded, then, walk, along == look.inner ? inner : outer);
                            return pose.transformPosition(new Vector3f((float) v[0], (float) v[1], (float) v[2]).div(16));
                        });
                        continue;
                    }
                    draw(out, name, look, clip, left, now, Double.NEGATIVE_INFINITY, (then, along) -> {
                        double[] v = BladeReach.at(clip, left, then, hips, along == look.inner ? inner : outer);
                        return pose.transformPosition(new Vector3f((float) v[0] * mirror, (float) v[1], (float) v[2]).div(16));
                    });
                }
            });
        }
    }
}
