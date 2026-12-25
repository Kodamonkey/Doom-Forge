package dev.doomforge.deep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.deep.Vhal;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.foe.FoeMove;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** How high the last cut goes by: rings close in on him at that height while he gathers, and then a sheet of fire. */
final class JudgementLook {
    private static final int EMBER = 0xFF6A1E;
    private static final int PALE = 0xFFE9B0;
    private static final float SWEEPS = 7;

    private JudgementLook() {
    }

    static void draw(Vhal vhal, FoeMove move, float partialTick, PoseStack poses, MultiBufferSource buffers) {
        float t = move.elapsed(vhal, partialTick);
        float height = (float) VhalBlows.JUDGEMENT_HEIGHT;
        double reach = HallPlan.FLOOR * 1.6;
        PoseStack.Pose pose = poses.last();
        VertexConsumer out = buffers.getBuffer(FloorLight.BRIGHT);
        if (t < move.windup()) {
            float share = t / move.windup();
            for (int i = 0; i < 4; i++) {
                float in = Mth.frac(share * 2.2F + i / 4F);
                double r = 2.5 + (1 - in) * 20;
                float alpha = (0.35F + 0.65F * share) * Mth.sin(in * Mth.PI);
                FloorLight.ring(out, pose, r, r + 0.9, height, FloorLight.argb(EMBER, 0.8F * alpha), FloorLight.argb(EMBER, 0));
                FloorLight.ring(out, pose, r - 0.07, r + 0.07, height, FloorLight.argb(PALE, alpha), FloorLight.argb(PALE, alpha));
            }
            return;
        }
        float after = (t - move.windup()) / SWEEPS;
        if (after > 1) {
            return;
        }
        double front = reach * (1 - (1 - after) * (1 - after));
        double tail = Math.max(1.5, front - 12);
        float alpha = 1 - after * after;
        FloorLight.ring(out, pose, tail, front, height, FloorLight.argb(EMBER, 0), FloorLight.argb(EMBER, 0.75F * alpha));
        FloorLight.ring(out, pose, front - 0.5, front, height + 0.02F, FloorLight.argb(PALE, alpha), FloorLight.argb(PALE, alpha));
    }
}
