package dev.doomforge.bestiary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.client.PosesBlows;
import dev.doomforge.foe.client.StruckPause;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * A body made of joints. On every frame it goes back to rest, lives ({@link #live}: it breathes, looks and walks),
 * and then its key poses are laid over that: the blow, the stagger, death.
 */
abstract class CreatureModel<T extends LivingEntity> extends HierarchicalModel<T> implements PosesBlows {
    /** A key pose with the parts it moves already found. */
    static final class Laid {
        private final ModelPart[] parts;
        private final Pose.Key[] keys;

        private Laid(ModelPart[] parts, Pose.Key[] keys) {
            this.parts = parts;
            this.keys = keys;
        }

        /** Takes the parts it names from however they are towards this pose; all the way with 1. */
        void lay(float weight) {
            if (weight <= 0) {
                return;
            }
            float w = Math.min(weight, 1.15f);
            for (int i = 0; i < parts.length; i++) {
                ModelPart part = parts[i];
                Pose.Key key = keys[i];
                var rest = part.getInitialPose();
                part.xRot += (rest.xRot + key.rx() - part.xRot) * w;
                part.yRot += (rest.yRot + key.ry() - part.yRot) * w;
                part.zRot += (rest.zRot + key.rz() - part.zRot) * w;
                part.x += (rest.x + key.x() - part.x) * w;
                part.y += (rest.y + key.y() - part.y) * w;
                part.z += (rest.z + key.z() - part.z) * w;
            }
        }
    }

    private final ModelPart root;
    private final ModelPart[] parts;
    /** How each was last drawn alive, for its death to start from there. The model is one for all of them. */
    private final Map<LivingEntity, float[]> alive = new WeakHashMap<>();
    /** Dead, it is no longer red all over. */
    private boolean dead;

    CreatureModel(ModelPart root, Function<ResourceLocation, RenderType> type) {
        super(type);
        this.root = root;
        parts = root.getAllParts().toArray(ModelPart[]::new);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    protected ModelPart find(String name) {
        return getAnyDescendantWithName(name).orElseThrow();
    }

    protected Laid lay(Pose pose) {
        Pose.Key[] keys = pose.keys();
        ModelPart[] found = new ModelPart[keys.length];
        for (int i = 0; i < keys.length; i++) {
            found[i] = find(keys[i].part());
        }
        return new Laid(found, keys);
    }

    @Override
    public final void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
        for (ModelPart part : parts) {
            part.resetPose();
        }
        float partial = Mth.clamp(age - entity.tickCount, 0, 1);
        dead = entity.deathTime > 3;
        if (entity.isDeadOrDying()) { // The blow it was making is gone already, before its death counts.
            float ticks = Math.max(0, entity.deathTime + partial - 1);
            recall(alive.get(entity), 1 - ease(ticks, 3, 9));
            die(entity, ticks);
            return;
        }
        live(entity, swing, Math.min(amount, 1), age, headYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
        FoeMove move = FoeMove.of(entity);
        partial = StruckPause.partial(entity, partial);
        if (move != null && move.staggered()) {
            stagger(entity, move.slumped(entity, partial), age);
        } else if (move != null) {
            float struck = move.struck(entity, partial);
            // One pose turns into the other without going through rest.
            float raised = struck >= 0.999f ? 0 : move.raised(entity, partial) / (1 - struck);
            strike(entity, move, raised, struck, partial);
        }
        remember(alive.computeIfAbsent(entity, e -> new float[parts.length * 6]));
    }

    private void remember(float[] to) {
        int i = 0;
        for (ModelPart part : parts) {
            to[i++] = part.xRot;
            to[i++] = part.yRot;
            to[i++] = part.zRot;
            to[i++] = part.x;
            to[i++] = part.y;
            to[i++] = part.z;
        }
    }

    /** From rest towards how it was last drawn alive. */
    private void recall(@Nullable float[] from, float weight) {
        if (from == null || weight <= 0) {
            return;
        }
        int i = 0;
        for (ModelPart part : parts) {
            part.xRot += (from[i++] - part.xRot) * weight;
            part.yRot += (from[i++] - part.yRot) * weight;
            part.zRot += (from[i++] - part.zRot) * weight;
            part.x += (from[i++] - part.x) * weight;
            part.y += (from[i++] - part.y) * weight;
            part.z += (from[i++] - part.z) * weight;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
        super.renderToBuffer(pose, out, light, dead ? OverlayTexture.NO_OVERLAY : overlay, colour);
    }

    /** Standing, looking around and walking. Angles in radians. */
    protected abstract void live(T entity, float swing, float amount, float age, float headYaw, float headPitch);

    /** @param raised lay it first; @param struck and this one over it */
    protected abstract void strike(T entity, FoeMove move, float raised, float struck, float partial);

    protected abstract void stagger(T entity, float slumped, float age);

    /** @param ticks since it died */
    protected abstract void die(T entity, float ticks);

    /** From 0 to 1 while {@code t} goes from {@code from} to {@code to}, easing at both ends. */
    protected static float ease(float t, float from, float to) {
        return (float) Mth.smoothstep(Mth.clamp((t - from) / (to - from), 0, 1));
    }
}
