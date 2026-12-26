package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.gear.client.SecondDagger;
import dev.doomforge.sorcery.SorceryAttachments;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The light of the Arcane Edge on a blade, in the hand of any player and in this one's own view. It is drawn with the
 * shape of the weapon itself, whichever it is: Minecraft puts the grip of a held weapon in one corner of its
 * picture and the point in the opposite one, and the light leaves the handle and the guard alone. It is strong around
 * the blade and thin over it: the weapon itself has to be seen.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class EdgeGlow {
    private static final int GREEN = 0x3DDC84;
    /** Dyes the blade with its own lights and shadows. */
    private static final RenderType DYE = type("doomforge_blade_dye", GameRenderer::getPositionTexColorShader,
            RenderStateShard.TRANSLUCENT_TRANSPARENCY, RenderStateShard.VIEW_OFFSET_Z_LAYERING);
    /** Adds light in the shape of the blade. */
    private static final RenderType LIGHT = type("doomforge_blade_light", GameRenderer::getRendertypeOutlineShader,
            RenderStateShard.LIGHTNING_TRANSPARENCY, RenderStateShard.VIEW_OFFSET_Z_LAYERING);
    /** The same, a hair further from the eye than the weapon, which hides whatever falls on itself: only the outline is left. */
    private static final RenderType HALO = type("doomforge_blade_halo", GameRenderer::getRendertypeOutlineShader,
            RenderStateShard.LIGHTNING_TRANSPARENCY, new RenderStateShard.LayeringStateShard("doomforge_behind", () -> {
                RenderSystem.getModelViewStack().pushMatrix().scale(1.004F, 1.004F, 1.004F);
                RenderSystem.applyModelViewMatrix();
            }, () -> {
                RenderSystem.getModelViewStack().popMatrix();
                RenderSystem.applyModelViewMatrix();
            }));
    /** Copies of the blade that spill its light around it: how far across, how far along, in blocks of the weapon, and how strong. */
    private static final float[][] SPILL = {
            {0.035F, 0, 0.5F}, {-0.035F, 0, 0.5F}, {0, 0.045F, 0.42F}, {0.075F, 0, 0.22F}, {-0.075F, 0, 0.22F}, {0, 0.09F, 0.18F}};
    /** The blade starts here on the way from the grip (0) to the point (1), and is lit in full a little further on. */
    private static final float GUARD = 0.41F;
    private static final float PAST_GUARD = 0.12F;
    /** Whole faces of the weapon are cut in pieces of this size, for the light is worked out at their corners. */
    private static final float PIECE = 0.125F;
    /** The glint of the beat: how long it takes from the guard to the point, and how far its light reaches. */
    private static final float GLINT_TICKS = 4;
    private static final float GLINT_WIDTH = 0.3F;
    private static final int WHITE = 0xFFFFFF;
    private static final float LIGHTING_TICKS = 7;
    private static final float DYING_TICKS = 8;
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST};

    /** Since when each blade in view has been lit, and since when it is out. */
    private static final Int2ObjectMap<Span> SEEN = new Int2ObjectOpenHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();

    /** When the last beat of this player's own opened. */
    private static long glintAt = Long.MIN_VALUE / 2;

    /** How lit the blade is at each place, from the grip (0) to the point (1). */
    private interface Light {
        float at(float place);
    }

    private static final class Span {
        private final long lit;
        private long out = -1;

        private Span(long lit) {
            this.lit = lit;
        }
    }

    private EdgeGlow() {
    }

    private static RenderType type(String name, Supplier<ShaderInstance> shader,
            RenderStateShard.TransparencyStateShard transparency, RenderStateShard.LayeringStateShard layering) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(shader))
                        .setTextureState(RenderStateShard.BLOCK_SHEET)
                        .setTransparencyState(transparency)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setLayeringState(layering)
                        .createCompositeState(false));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = AnimClock.ticks();
        SEEN.values().removeIf(s -> s.out >= 0 && now - s.out > DYING_TICKS);
        for (AbstractClientPlayer player : mc.level.players()) {
            Span span = SEEN.get(player.getId());
            if (SorceryAttachments.edgeLit(player)) {
                if (span == null || span.out >= 0) {
                    SEEN.put(player.getId(), new Span(now));
                }
            } else if (span != null && span.out < 0) {
                span.out = now;
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SEEN.clear();
        noGlint();
    }

    /** With the new core: a white line runs along this player's blade, for the beat opens now. */
    public static void glint(long now) {
        glintAt = now;
    }

    /** The strike that had that beat was cut. */
    public static void noGlint() {
        glintAt = Long.MIN_VALUE / 2;
    }

    /** How long ago it began, or -1 if there is none on this player's blade. */
    private static float glinting(AbstractClientPlayer player, double now) {
        float age = (float) (now - glintAt);
        return player == Minecraft.getInstance().player && age >= 0 && age < GLINT_TICKS ? age : -1;
    }

    /** What this player holds, as it was just drawn in first person. */
    public static void inOwnHand(AbstractClientPlayer player, ItemStack stack, boolean right, PoseStack poses,
            MultiBufferSource buffers, double now) {
        Span span = SEEN.get(player.getId());
        float glint = glinting(player, now);
        if (span == null && glint < 0) {
            return;
        }
        if (buffers instanceof MultiBufferSource.BufferSource source) {
            source.endBatch(); // The weapon first: drawn after its light it would cover it.
        }
        ItemDisplayContext context = right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        if (span != null) {
            draw(player, stack, context, !right, poses, buffers, (float) (now - span.lit),
                    span.out < 0 ? 0 : (float) (now - span.out));
        }
        if (glint >= 0) {
            drawGlint(player, stack, context, !right, poses, buffers, glint);
        }
    }

    private static void drawGlint(AbstractClientPlayer player, ItemStack stack, ItemDisplayContext context, boolean left,
            PoseStack poses, MultiBufferSource buffers, float age) {
        float middle = Mth.lerp(age / GLINT_TICKS, GUARD, 1 + GLINT_WIDTH / 2);
        Light light = place -> Mth.clamp(1 - Math.abs(place - middle) / GLINT_WIDTH, 0, 1);
        onBlade(player, stack, context, left, poses, (pose, pass) -> {
            blade(buffers.getBuffer(LIGHT), pose, pass, 0, 0, WHITE, 1, light, false);
            VertexConsumer halo = buffers.getBuffer(HALO);
            for (float[] spill : SPILL) {
                blade(halo, pose, pass, spill[0], spill[1], WHITE, spill[2], light, false);
            }
        });
    }

    /** Every layer of the weapon, where it has just been drawn. */
    private static void onBlade(AbstractClientPlayer player, ItemStack stack, ItemDisplayContext context, boolean left,
            PoseStack poses, BiConsumer<Matrix4f, BakedModel> paint) {
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, player.getId());
        poses.pushPose();
        model = ClientHooks.handleCameraTransforms(poses, model, context, left);
        poses.translate(-0.5F, -0.5F, -0.5F);
        Matrix4f pose = poses.last().pose();
        for (BakedModel pass : model.getRenderPasses(stack, true)) {
            paint.accept(pose, pass);
        }
        poses.popPose();
    }

    private static void draw(AbstractClientPlayer player, ItemStack stack, ItemDisplayContext context, boolean left,
            PoseStack poses, MultiBufferSource buffers, float age, float dying) {
        float strength = (1 - Mth.clamp(dying / DYING_TICKS, 0, 1)) * (1 + 0.08F * Mth.sin(age * 0.55F));
        // Runs up from the guard to the point, with a flash as it gets there.
        float front = Mth.clamp(age / LIGHTING_TICKS, 0, 1) * 1.4F;
        float flash = Mth.clamp(1 - Math.abs(age - LIGHTING_TICKS) / 5, 0, 1);
        if (strength <= 0 || !CombatWeapons.isComboWeapon(stack)) {
            return;
        }
        Light light = place -> Mth.clamp((front - place) / 0.4F, 0, 1);
        onBlade(player, stack, context, left, poses, (pose, pass) -> {
            blade(buffers.getBuffer(DYE), pose, pass, 0, 0, 0x6CF5AC, 0.4F * strength, light, true);
            blade(buffers.getBuffer(LIGHT), pose, pass, 0, 0, GREEN, (0.12F + 0.6F * flash) * strength, light, false);
            VertexConsumer halo = buffers.getBuffer(HALO);
            for (float[] spill : SPILL) {
                blade(halo, pose, pass, spill[0], spill[1], GREEN, spill[2] * (1 + flash) * strength, light, false);
            }
        });
    }

    /** @param solid the strength goes to the transparency, else to the colour, which is all that added light has */
    private static void blade(VertexConsumer out, Matrix4f pose, BakedModel model, float across, float along, int rgb,
            float strength, Light light, boolean solid) {
        // Across the blade is towards the lower right corner of the picture; along it, towards the upper right.
        float dx = (across + along) * Mth.SQRT_OF_TWO / 2;
        float dy = (along - across) * Mth.SQRT_OF_TWO / 2;
        Vector3f at = new Vector3f();
        for (Direction side : SIDES) {
            RANDOM.setSeed(42L);
            List<BakedQuad> quads = model.getQuads(null, side, RANDOM);
            for (BakedQuad quad : quads) {
                int[] v = quad.getVertices();
                int down = pieces(v, 0, 1);
                int over = pieces(v, 1, 2);
                for (int piece = 0; piece < down * over; piece++) {
                    float a = piece % down;
                    float b = piece / down;
                    if ((mix(v, 0, (a + 0.5F) / down, (b + 0.5F) / over) + mix(v, 1, (a + 0.5F) / down, (b + 0.5F) / over)) / 2
                            < GUARD - PIECE) {
                        continue; // The handle.
                    }
                    for (int i = 0; i < 4; i++) {
                        float s = (i == 1 || i == 2 ? a + 1 : a) / down;
                        float t = (i >= 2 ? b + 1 : b) / over;
                        float x = mix(v, 0, s, t);
                        float y = mix(v, 1, s, t);
                        float place = (x + y) / 2;
                        float lit = Mth.clamp((place - GUARD) / PAST_GUARD, 0, 1) * light.at(place);
                        float shown = Mth.clamp(strength * lit, 0, 1);
                        float shade = solid ? 1 : shown;
                        pose.transformPosition(x + dx, y + dy, mix(v, 2, s, t), at);
                        out.addVertex(at.x, at.y, at.z).setUv(mix(v, 4, s, t), mix(v, 5, s, t))
                                .setColor((rgb >> 16 & 255) / 255F * shade, (rgb >> 8 & 255) / 255F * shade, (rgb & 255) / 255F * shade,
                                        solid ? shown : 1);
                    }
                }
            }
        }
    }

    private static int pieces(int[] quad, int from, int to) {
        float x = value(quad, to, 0) - value(quad, from, 0);
        float y = value(quad, to, 1) - value(quad, from, 1);
        return Math.max(1, Mth.ceil(Math.max(Math.abs(x), Math.abs(y)) / PIECE - 1.0E-3F));
    }

    private static float value(int[] quad, int corner, int which) {
        return Float.intBitsToFloat(quad[corner * (quad.length / 4) + which]);
    }

    /** Something of a quad between its corners: {@code s} from the first to the second, {@code t} from the second to the third. */
    private static float mix(int[] quad, int which, float s, float t) {
        return Mth.lerp(t, Mth.lerp(s, value(quad, 0, which), value(quad, 1, which)),
                Mth.lerp(s, value(quad, 3, which), value(quad, 2, which)));
    }

    /** Seen from outside: the same place in which {@code ItemInHandLayer} has just drawn the weapon. */
    static final class InHand extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        InHand(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
            Span span = SEEN.get(player.getId());
            boolean right = player.getMainArm() == HumanoidArm.RIGHT;
            float glint = glinting(player, AnimClock.ticks() + partialTick);
            ItemStack weapon = player.getMainHandItem();
            if (glint >= 0) {
                hand(poses, buffers, right, (context, at, out) -> drawGlint(player, weapon, context, !right, at, out, glint));
            }
            if (span == null) {
                return;
            }
            float now = AnimClock.ticks() - span.lit + partialTick;
            float dying = span.out < 0 ? 0 : AnimClock.ticks() - span.out + partialTick;
            hand(poses, buffers, right, (context, at, out) -> draw(player, weapon, context, !right, at, out, now, dying));
            if (SecondDagger.drawn(player)) {
                hand(poses, buffers, !right, (context, at, out) -> draw(player, weapon, context, right, at, out, now, dying));
            }
        }

        private void hand(PoseStack poses, MultiBufferSource buffers, boolean right, InPlace paint) {
            poses.pushPose();
            getParentModel().translateToHand(right ? HumanoidArm.RIGHT : HumanoidArm.LEFT, poses);
            poses.mulPose(Axis.XP.rotationDegrees(-90));
            poses.mulPose(Axis.YP.rotationDegrees(180));
            poses.translate((right ? 1 : -1) / 16.0F, 0.125F, -0.625F);
            EnergyQueue.draw(poses, buffers, (at, out) -> paint.draw(
                    right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, at, out));
            poses.popPose();
        }

        private interface InPlace {
            void draw(ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers);
        }
    }
}
