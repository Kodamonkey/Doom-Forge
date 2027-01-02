package dev.doomforge.foe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.BoggedModel;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.PiglinModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Bogged;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Zombie;

/** Minecraft's own models, posed on top by {@link Biped}. Everything else about them stays as it was. */
final class BipedModels {
    private static final float HIPS = 12;
    private static final float ENDERMAN_HIPS = -4;

    private BipedModels() {
    }

    static final class OfZombie<T extends Zombie> extends ZombieModel<T> implements PosesBlows {
        private final Biped biped = Biped.of(this, HIPS);

        OfZombie(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            attackTime = biped.begin(entity) ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            biped.end(entity, age);
            hat.copyFrom(head);
        }
    }

    static final class OfDrowned<T extends Zombie> extends DrownedModel<T> implements PosesBlows {
        private final Biped biped = Biped.of(this, HIPS);

        OfDrowned(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            attackTime = biped.begin(entity) ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            biped.end(entity, age);
            hat.copyFrom(head);
        }
    }

    static final class OfZombieVillager<T extends Zombie> extends ZombieVillagerModel<T> implements PosesBlows {
        private final Biped biped = Biped.of(this, HIPS);

        OfZombieVillager(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            attackTime = biped.begin(entity) ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            biped.end(entity, age);
            hat.copyFrom(head);
        }
    }

    static final class OfSkeleton<T extends Mob & RangedAttackMob> extends SkeletonModel<T> implements PosesBlows {
        private final Biped biped = Biped.of(this, HIPS);

        OfSkeleton(ModelPart root) {
            super(root);
        }

        @Override
        public void translateToHand(HumanoidArm side, PoseStack pose) {
            super.translateToHand(side, pose);
            biped.layFlat(side, pose);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            attackTime = biped.begin(entity) ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            biped.end(entity, age);
            hat.copyFrom(head);
        }
    }

    static final class OfBogged extends BoggedModel implements PosesBlows {
        private final Biped biped = Biped.of(this, HIPS);

        OfBogged(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(Bogged entity, float swing, float amount, float age, float headYaw, float headPitch) {
            attackTime = biped.begin(entity) ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            biped.end(entity, age);
            hat.copyFrom(head);
        }
    }

    static final class OfPiglin<T extends Mob> extends PiglinModel<T> implements PosesBlows {
        private final Biped biped = Biped.of(this, HIPS);

        OfPiglin(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            attackTime = biped.begin(entity) ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            biped.end(entity, age);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            jacket.copyFrom(body);
            hat.copyFrom(head);
        }
    }

    static final class OfEnderman<T extends LivingEntity> extends EndermanModel<T> implements PosesBlows {
        private final Biped biped = Biped.of(this, ENDERMAN_HIPS);

        OfEnderman(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            attackTime = biped.begin(entity) ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            float jaw = creepy ? 5 : 0; // The lower half of the head stays where it was when it opens its mouth.
            biped.end(entity, age);
            hat.copyFrom(head);
            hat.y += jaw;
        }
    }

    static final class OfIllager<T extends AbstractIllager> extends IllagerModel<T> implements PosesBlows {
        private final ModelPart crossedArms;
        private final ModelPart rightArm;
        private final ModelPart leftArm;
        private final Biped biped;

        OfIllager(ModelPart root) {
            super(root);
            crossedArms = root.getChild("arms");
            rightArm = root.getChild("right_arm");
            leftArm = root.getChild("left_arm");
            biped = new Biped(root.getChild("head"), root.getChild("body"), rightArm, leftArm,
                    root.getChild("right_leg"), root.getChild("left_leg"), HIPS);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            boolean posed = biped.begin(entity);
            attackTime = posed ? 0 : attackTime;
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            if (posed) {
                crossedArms.visible = false;
                rightArm.visible = true;
                leftArm.visible = true;
            }
            biped.end(entity, age);
        }
    }
}
