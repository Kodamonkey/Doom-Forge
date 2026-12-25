package dev.doomforge.rival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.deep.client.FloorLight;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.rival.Oren;
import dev.doomforge.rival.core.OrenBlows;
import dev.doomforge.rival.core.OrenTuning;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Oren and his oath: the blade and the runes on fire, and a ring round his feet that goes out as it runs out. */
final class OrenRenderer extends SwornRenderer<Oren, OrenModel> {
    private static final int LIT = 6;
    /** One for each second that the oath lasts. */
    private static final int MARKS = 12;
    private static final int TICKS_EACH = 20;
    private static final double INNER = 1.35;
    private static final double OUTER = 1.75;
    private static final int EMBER = 0xFF6A14;
    private static final int HOT = 0xFFA03C;

    OrenRenderer(EntityRendererProvider.Context context, OrenModel model) {
        super(context, model, "oren", "oren_shine", Oren.DIES, LIT);
        addLayer(new Blaze(this));
    }

    @Override
    public void render(Oren oren, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(oren, yaw, partialTick, pose, buffers, light);
        if (!oren.isAlive()) {
            return;
        }
        FoeMove move = FoeMove.of(oren);
        if (move != null && move.id().equals(OrenBlows.OATH) && move.phase(oren, partialTick) == StrikePhase.WINDUP) {
            ground(move.elapsed(oren, partialTick) / move.windup(), pose.last(), buffers);
        }
        if (oren.sworn()) {
            ring(oren, partialTick, pose.last(), buffers);
        }
    }

    /** While he swears: the ground that is going to shake, filling up from his feet until it does. */
    private static void ground(float done, PoseStack.Pose at, MultiBufferSource buffers) {
        double reach = OrenTuning.defaults().oath().reach();
        int edge = FloorLight.argb(EMBER, 0.85F);
        FloorLight.ring(buffers.getBuffer(FloorLight.FLAT), at, reach - 0.12, reach, 0.03F, edge, edge);
        FloorLight.ring(buffers.getBuffer(FloorLight.FLAT), at, 0, reach * Mth.clamp(done, 0.05F, 1), 0.025F,
                FloorLight.argb(EMBER, 0.12F), FloorLight.argb(EMBER, 0.42F));
    }

    /** From wherever he is seen, how much is left of it. */
    private static void ring(Oren oren, float partialTick, PoseStack.Pose at, MultiBufferSource buffers) {
        float left = (oren.oathLeft() - partialTick) / TICKS_EACH;
        float beat = 0.75F + 0.25F * Mth.sin((oren.tickCount + partialTick) * 0.35F);
        VertexConsumer out = buffers.getBuffer(FloorLight.FLAT);
        FloorLight.ring(out, at, 0.2, OUTER, 0.03F, FloorLight.argb(EMBER, 0.4F * beat), FloorLight.argb(EMBER, 0.08F));
        double each = 2 * Math.PI / MARKS;
        for (int i = 0; i < MARKS; i++) {
            float lit = Mth.clamp(left - i, 0, 1);
            if (lit > 0) {
                int colour = FloorLight.argb(FloorLight.mix(EMBER, HOT, lit), 0.35F + 0.6F * lit);
                FloorLight.arc(out, at, each * (i + 0.14), each * (i + 0.86), INNER, OUTER, 0.035F, colour, colour, 3);
            }
        }
    }

    private static final class Blaze extends RenderLayer<Oren, OrenModel> {
        private static final RenderType FIRE = RenderType.eyes(texture("oren_oath"));

        Blaze(OrenRenderer of) {
            super(of);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Oren oren, float limbSwing, float amount,
                float partialTick, float age, float yaw, float pitch) {
            if (!oren.sworn() || oren.isInvisible() || getParentModel().dying > 0) {
                return;
            }
            float lit = Math.min(1, oren.oathLeft() / 20F) * (0.85F + 0.15F * Mth.sin(age * 0.5F));
            getParentModel().renderToBuffer(pose, buffers.getBuffer(FIRE), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, FastColor.ARGB32.colorFromFloat(1, lit, lit * 0.62F, lit * 0.3F));
        }
    }
}
