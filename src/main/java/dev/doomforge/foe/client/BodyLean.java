package dev.doomforge.foe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.foe.FoeMove;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Warns with the whole body, whatever its model is: it draws back and crouches, and throws itself forward. */
final class BodyLean {
    /**
     * @param pitch  degrees; positive lowers the front
     * @param ahead  blocks, for a body one block long
     * @param height share of its own height
     */
    private record Key(float pitch, float ahead, float height) {}

    private record Lean(Key raised, Key struck) {}

    private static final Lean COMMON = new Lean(new Key(-14, -0.12f, 0.94f), new Key(20, 0.2f, 1));
    private static final Map<String, Lean> LEANS = Map.of(
            "spider_bite", new Lean(new Key(-20, -0.15f, 1), new Key(8, 0.25f, 0.95f)),
            "spider_leap", new Lean(new Key(6, -0.25f, 0.72f), new Key(-14, 0, 1.05f)),
            "mite_lunge", new Lean(new Key(-34, -0.15f, 0.95f), new Key(16, 0.3f, 1)),
            "hoglin_ram", new Lean(new Key(6, -0.28f, 0.92f), new Key(-8, 0.25f, 1)),
            "ravager_bite", new Lean(new Key(-9, -0.22f, 0.98f), new Key(6, 0.2f, 0.97f)),
            "blaze_burst", new Lean(new Key(-24, -0.2f, 0.95f), new Key(30, 0.3f, 1)));
    private static final Key SLUMP = new Key(12, 0, 0.84f);

    private BodyLean() {
    }

    static void apply(LivingEntity entity, FoeMove move, float partialTick, PoseStack pose) {
        Lean lean = LEANS.getOrDefault(move.id(), COMMON);
        float held = StruckPause.partial(entity, partialTick);
        float raised = move.raised(entity, held);
        float struck = move.struck(entity, held);
        float slumped = move.slumped(entity, held);
        float pitch = lean.raised.pitch * raised + lean.struck.pitch * struck + SLUMP.pitch * slumped;
        float ahead = lean.raised.ahead * raised + lean.struck.ahead * struck;
        float height = 1 + (lean.raised.height - 1) * raised + (lean.struck.height - 1) * struck
                + (SLUMP.height - 1) * slumped;
        float roll = slumped * 5 * Mth.sin((entity.tickCount + partialTick) * 0.35f);
        float yaw = 180 - Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0, 0, -ahead * Math.max(0.7f, entity.getBbWidth()));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(1 + (1 - height) * 0.4f, height, 1 + (1 - height) * 0.4f);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
    }
}
