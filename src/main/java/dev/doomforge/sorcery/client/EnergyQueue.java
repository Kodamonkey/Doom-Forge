package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Keeps the {@link EnergyShapes} of entities until the rest of the world is drawn. They leave no mark on
 * the depth of the image, so a mob drawn after them would cover them even from behind.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class EnergyQueue {
    private static final List<Waiting> WAITING = new ArrayList<>();
    private static boolean worldBeingDrawn;

    private record Waiting(PoseStack poses, BiConsumer<PoseStack, MultiBufferSource> shapes) {}

    private EnergyQueue() {
    }

    /** At once outside of the world: an entity in a menu. */
    public static void draw(PoseStack poses, MultiBufferSource buffers, BiConsumer<PoseStack, MultiBufferSource> shapes) {
        if (!worldBeingDrawn) {
            shapes.accept(poses, buffers);
            return;
        }
        PoseStack copy = new PoseStack();
        copy.last().pose().set(poses.last().pose());
        copy.last().normal().set(poses.last().normal());
        WAITING.add(new Waiting(copy, shapes));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            WAITING.clear();
            worldBeingDrawn = true;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            worldBeingDrawn = false;
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            WAITING.forEach(w -> w.shapes.accept(w.poses, buffers));
            WAITING.clear();
            buffers.endBatch();
        }
    }
}
