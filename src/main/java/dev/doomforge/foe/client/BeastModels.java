package dev.doomforge.foe.client;

import dev.doomforge.foe.FoeMove;
import net.minecraft.client.model.HoglinModel;
import net.minecraft.client.model.RavagerModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;

/** Beasts that move something of their own besides leaning with the whole body ({@link BodyLean}). */
final class BeastModels {
    private BeastModels() {
    }

    private static float partial(LivingEntity entity, float age) {
        return StruckPause.partial(entity, Mth.clamp(age - entity.tickCount, 0, 1));
    }

    /** Raises its front legs. */
    static final class OfSpider<T extends Entity> extends SpiderModel<T> {
        private final ModelPart rightFront;
        private final ModelPart leftFront;
        private final ModelPart rightMiddle;
        private final ModelPart leftMiddle;

        OfSpider(ModelPart root) {
            super(root);
            rightFront = root.getChild("right_front_leg");
            leftFront = root.getChild("left_front_leg");
            rightMiddle = root.getChild("right_middle_front_leg");
            leftMiddle = root.getChild("left_middle_front_leg");
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            if (!(entity instanceof LivingEntity living)) {
                return;
            }
            FoeMove move = FoeMove.of(living);
            if (move == null) {
                return;
            }
            float p = partial(living, age);
            float up = move.raised(entity, p);
            float down = move.struck(entity, p);
            float limp = move.slumped(entity, p);
            boolean leap = move.id().equals("spider_leap");
            // A leg points sideways and hangs with z: less than nothing raises it, and y takes it ahead.
            float front = (leap ? -0.35f : 1.25f) * up + 0.1f * down - 0.35f * limp;
            float ahead = 0.35f * up + 0.45f * down;
            rightFront.zRot += front;
            leftFront.zRot -= front;
            rightFront.yRot -= ahead;
            leftFront.yRot += ahead;
            float middle = (leap ? -0.35f : 0.55f) * up - 0.35f * limp;
            rightMiddle.zRot += middle;
            leftMiddle.zRot -= middle;
            rightMiddle.yRot -= ahead * 0.6f;
            leftMiddle.yRot += ahead * 0.6f;
        }
    }

    /** Lowers its tusks. Minecraft's own toss of the head is the blow. */
    static final class OfHoglin<T extends Mob & HoglinBase> extends HoglinModel<T> {
        private final ModelPart head;

        OfHoglin(ModelPart root) {
            super(root);
            head = root.getChild("head");
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            FoeMove move = FoeMove.of(entity);
            if (move != null) {
                float p = partial(entity, age);
                head.xRot += 0.45f * move.raised(entity, p) + 0.4f * move.slumped(entity, p);
                head.yRot += 0.3f * move.raised(entity, p);
            }
        }
    }

    /** Raises its head with the mouth open. Minecraft's own bite is the blow. */
    static final class OfRavager extends RavagerModel {
        private final ModelPart head;
        private final ModelPart mouth;

        OfRavager(ModelPart root) {
            super(root);
            head = root.getChild("neck").getChild("head");
            mouth = head.getChild("mouth");
        }

        @Override
        public void setupAnim(Ravager entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            FoeMove move = FoeMove.of(entity);
            if (move != null) {
                float up = move.raised(entity, partial(entity, age));
                head.xRot += -0.55f * up + 0.5f * move.slumped(entity, partial(entity, age));
                mouth.xRot += 0.7f * up;
            }
        }
    }
}
