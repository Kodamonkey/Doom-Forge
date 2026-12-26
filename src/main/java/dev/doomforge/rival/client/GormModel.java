package dev.doomforge.rival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.client.PosesBlows;
import dev.doomforge.foe.client.StruckPause;
import dev.doomforge.rival.Gorm;
import dev.doomforge.rival.core.GormBlows;
import dev.doomforge.rival.core.GormPose;
import dev.doomforge.rival.core.GormPose.Joint;
import dev.doomforge.rival.core.GormPoser;
import dev.doomforge.rival.core.GormPoser.Act;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** His body, posed by {@link GormPoser}. */
final class GormModel extends EntityModel<Gorm> implements PosesBlows {
    /** Ticks to go from one movement to the next without a jump. */
    private static final float BLEND = 4;
    private static final float SITS_DOWN = 16;
    private static final float HIPS_HEIGHT = 8;
    private static final float GATE = 115;

    private final ModelPart root;
    private final Map<Joint, ModelPart> joints = new EnumMap<>(Joint.class);
    private final ModelPart hips;
    private final ModelPart gateRight;
    private final ModelPart gateLeft;
    private final ModelPart chains;
    private final GormPose pose = new GormPose();
    private float partialTick;
    private boolean dying;

    GormModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        ModelPart belly = hips.getChild("belly");
        ModelPart chest = belly.getChild("chest");
        ModelPart armRight = chest.getChild("arm_right");
        ModelPart armLeft = chest.getChild("arm_left");
        ModelPart legRight = hips.getChild("leg_right");
        ModelPart legLeft = hips.getChild("leg_left");
        gateRight = chest.getChild("gate_right");
        gateLeft = chest.getChild("gate_left");
        chains = chest.getChild("chains");
        joints.put(Joint.HIPS, hips);
        joints.put(Joint.BELLY, belly);
        joints.put(Joint.CHEST, chest);
        joints.put(Joint.HEAD, chest.getChild("head"));
        joints.put(Joint.ARM_RIGHT, armRight);
        joints.put(Joint.FORE_RIGHT, armRight.getChild("fore_right"));
        joints.put(Joint.ARM_LEFT, armLeft);
        joints.put(Joint.FORE_LEFT, armLeft.getChild("fore_left"));
        joints.put(Joint.LEG_RIGHT, legRight);
        joints.put(Joint.SHIN_RIGHT, legRight.getChild("shin_right"));
        joints.put(Joint.LEG_LEFT, legLeft);
        joints.put(Joint.SHIN_LEFT, legLeft.getChild("shin_left"));
    }

    @Override
    public void prepareMobModel(Gorm gorm, float walk, float pace, float partial) {
        partialTick = partial;
    }

    @Override
    public void setupAnim(Gorm gorm, float walk, float pace, float age, float headYaw, float headPitch) {
        FoeMove move = FoeMove.of(gorm);
        dying = gorm.deathTime > 0;
        float t = gorm.actAge() + partialTick;
        Object now;
        GormPoser.stand(pose, age, walk * 0.5f, Math.min(1, pace * 1.7f));
        if (dying) {
            now = Act.DYING;
            GormPoser.act(pose, Act.DYING, gorm.deathTime + partialTick, 1);
        } else if (gorm.act() == Gorm.Act.SEATED) {
            now = Act.SEATED;
            float down = Mth.clamp(t / SITS_DOWN, 0, 1);
            GormPoser.act(pose, Act.SEATED, age, down * down * (3 - 2 * down));
        } else if (gorm.act() == Gorm.Act.RISING) {
            now = Act.RISING;
            GormPoser.act(pose, Act.RISING, t, 1);
        } else if (move != null && move.staggered()) {
            now = gorm.open() ? Act.OPEN : Act.REELING;
            GormPoser.act(pose, (Act) now, age, move.slumped(gorm, StruckPause.partial(gorm, partialTick)));
        } else if (move != null) {
            now = move;
            strike(gorm, move);
        } else {
            now = Gorm.Act.UP;
            pose.nudge(Joint.HEAD, Mth.clamp(headPitch, -20, 25), Mth.clamp(headYaw, -40, 40), 0);
        }
        blend(gorm.look, now, age);
        apply(age);
    }

    private void strike(Gorm gorm, FoeMove move) {
        float partial = StruckPause.partial(gorm, partialTick);
        float raised = move.raised(gorm, partial);
        float struck = move.struck(gorm, partial);
        GormPoser.blow(pose, move.id(), raised, struck);
        if (move.id().equals(GormBlows.CHARGE)) {
            float t = move.elapsed(gorm, partial);
            GormPoser.scrape(pose, t, Mth.clamp(raised, 0, 1));
            // Only while he runs: afterwards he is brought up by his own weight.
            float over = Mth.clamp((t - move.windup() - move.active()) / 4, 0, 1);
            GormPoser.run(pose, t - move.windup(), struck * (1 - over));
        }
    }

    /** Whatever he was doing, he goes from there to what he does now. */
    private void blend(Gorm.Look look, Object now, float age) {
        if (!now.equals(look.move)) {
            look.before.from(look.shown);
            look.move = now;
            look.since = look.known ? age : age - BLEND;
            look.known = true;
        }
        float share = Mth.clamp((age - look.since) / BLEND, 0, 1);
        if (share < 1) {
            GormPose to = pose.copy();
            pose.from(look.before).towards(to, share * share * (3 - 2 * share));
        }
        look.shown.from(pose);
    }

    private void apply(float age) {
        joints.forEach((joint, part) -> {
            part.xRot = pose.get(joint, 0) * Mth.DEG_TO_RAD;
            part.yRot = pose.get(joint, 1) * Mth.DEG_TO_RAD;
            part.zRot = pose.get(joint, 2) * Mth.DEG_TO_RAD;
        });
        hips.y = HIPS_HEIGHT + pose.solve();
        hips.z = -pose.ahead();
        gateRight.yRot = GATE * pose.gates() * Mth.DEG_TO_RAD;
        gateLeft.yRot = -gateRight.yRot;
        // Iron hangs straight down, whatever his back does.
        chains.xRot = Mth.clamp(-(joints.get(Joint.CHEST).xRot + joints.get(Joint.BELLY).xRot + hips.xRot), -0.9f, 0.3f)
                + 0.05f * Mth.sin(age * 0.11f);
    }

    /** Nobody dies red from head to foot: his fire goes out instead. */
    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer out, int light, int overlay, int colour) {
        root.render(poses, out, light, dying ? OverlayTexture.NO_OVERLAY : overlay, colour);
    }

    /** Over his brow, and ahead of the crucible. */
    @Nullable
    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0, 3.9f, 0.9f);
    }
}
