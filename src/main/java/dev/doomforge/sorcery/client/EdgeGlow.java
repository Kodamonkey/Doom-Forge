package dev.doomforge.sorcery.client;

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
import net.minecraft.client.renderer.entity.ItemRenderer;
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
 * picture and the point in the opposite one, and the light fades towards the grip.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class EdgeGlow {
    private static final int GREEN = 0x3DDC84;
    /** Dyes the blade with its own lights and shadows. */
    private static final RenderType DYE = type("doomforge_blade_dye", GameRenderer::getPositionTexColorShader,
            RenderStateShard.TRANSLUCENT_TRANSPARENCY);
    /** Adds light in the shape of the blade. */
    private static final RenderType LIGHT = type("doomforge_blade_light", GameRenderer::getRendertypeOutlineShader,
            RenderStateShard.LIGHTNING_TRANSPARENCY);
    /** Copies of the blade that spill its light around it: how far across, how far along, in blocks of the weapon, and how strong. */
    private static final float[][] SPILL = {
            {0.035F, 0, 0.32F}, {-0.035F, 0, 0.32F}, {0, 0.045F, 0.26F}, {0.075F, 0, 0.14F}, {-0.075F, 0, 0.14F}, {0, 0.09F, 0.12F}};
    private static final float LIGHTING_TICKS = 7;
    private static final float DYING_TICKS = 8;
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST};

    /** Since when each blade in view has been lit, and since when it is out. */
    private static final Int2ObjectMap<Span> SEEN = new Int2ObjectOpenHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();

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
            RenderStateShard.TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(shader))
                        .setTextureState(RenderStateShard.BLOCK_SHEET)
                        .setTransparencyState(transparency)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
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
    }

    /** What this player holds, as it was just drawn in first person. */
    public static void inOwnHand(AbstractClientPlayer player, ItemStack stack, boolean right, PoseStack poses,
            MultiBufferSource buffers, double now) {
        Span span = SEEN.get(player.getId());
        if (span != null) {
            if (buffers instanceof MultiBufferSource.BufferSource source) {
                source.endBatch(); // The weapon first: drawn after its light it would cover it.
            }
            draw(player, stack, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                    !right, poses, buffers, (float) (now - span.lit), span.out < 0 ? 0 : (float) (now - span.out));
        }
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
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        BakedModel model = renderer.getModel(stack, player.level(), player, player.getId());
        poses.pushPose();
        model = ClientHooks.handleCameraTransforms(poses, model, context, left);
        poses.translate(-0.5F, -0.5F, -0.5F);
        Matrix4f pose = poses.last().pose();
        for (BakedModel pass : model.getRenderPasses(stack, true)) {
            blade(buffers.getBuffer(DYE), pose, pass, 0, 0, 0x6CF5AC, 0.78F * strength, front, true);
            VertexConsumer light = buffers.getBuffer(LIGHT);
            blade(light, pose, pass, 0, 0, GREEN, (0.3F + 0.5F * flash) * strength, front, false);
            for (float[] spill : SPILL) {
                blade(light, pose, pass, spill[0], spill[1], GREEN, spill[2] * (1 + flash) * strength, front, false);
            }
        }
        poses.popPose();
    }

    /** @param solid the strength goes to the transparency, else to the colour, which is all that added light has */
    private static void blade(VertexConsumer out, Matrix4f pose, BakedModel model, float across, float along, int rgb,
            float strength, float front, boolean solid) {
        // Across the blade is towards the lower right corner of the picture; along it, towards the upper right.
        float dx = (across + along) * Mth.SQRT_OF_TWO / 2;
        float dy = (along - across) * Mth.SQRT_OF_TWO / 2;
        Vector3f at = new Vector3f();
        for (Direction side : SIDES) {
            RANDOM.setSeed(42L);
            List<BakedQuad> quads = model.getQuads(null, side, RANDOM);
            for (BakedQuad quad : quads) {
                int[] v = quad.getVertices();
                int stride = v.length / 4;
                for (int i = 0; i < 4; i++) {
                    float x = Float.intBitsToFloat(v[i * stride]);
                    float y = Float.intBitsToFloat(v[i * stride + 1]);
                    float place = (x + y) / 2;
                    float lit = Mth.clamp(place * 1.25F, 0, 1) * Mth.clamp((front - place) / 0.4F, 0, 1);
                    float s = Mth.clamp(strength * lit, 0, 1);
                    float shade = solid ? 1 : s;
                    pose.transformPosition(x + dx, y + dy, Float.intBitsToFloat(v[i * stride + 2]), at);
                    out.addVertex(at.x, at.y, at.z)
                            .setUv(Float.intBitsToFloat(v[i * stride + 4]), Float.intBitsToFloat(v[i * stride + 5]))
                            .setColor((rgb >> 16 & 255) / 255F * shade, (rgb >> 8 & 255) / 255F * shade, (rgb & 255) / 255F * shade,
                                    solid ? s : 1);
                }
            }
        }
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
            if (span == null) {
                return;
            }
            ItemStack weapon = player.getMainHandItem();
            boolean right = player.getMainArm() == HumanoidArm.RIGHT;
            float now = AnimClock.ticks() - span.lit + partialTick;
            float dying = span.out < 0 ? 0 : AnimClock.ticks() - span.out + partialTick;
            hand(poses, buffers, player, weapon, right, now, dying);
            if (SecondDagger.drawn(player)) {
                hand(poses, buffers, player, weapon, !right, now, dying);
            }
        }

        private void hand(PoseStack poses, MultiBufferSource buffers, AbstractClientPlayer player, ItemStack weapon,
                boolean right, float age, float dying) {
            poses.pushPose();
            getParentModel().translateToHand(right ? HumanoidArm.RIGHT : HumanoidArm.LEFT, poses);
            poses.mulPose(Axis.XP.rotationDegrees(-90));
            poses.mulPose(Axis.YP.rotationDegrees(180));
            poses.translate((right ? 1 : -1) / 16.0F, 0.125F, -0.625F);
            EnergyQueue.draw(poses, buffers, (at, out) -> EdgeGlow.draw(player, weapon,
                    right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, !right,
                    at, out, age, dying));
            poses.popPose();
        }
    }
}
