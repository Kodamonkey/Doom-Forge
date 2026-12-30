package dev.doomforge.foe.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Shows what the server says that each creature is doing ({@link FoeMove}). */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class FoeLook {
    private static final float TURN_PER_TICK = 30;

    private FoeLook() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        ThreatArcs.startTick();
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide || !(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        FoeMove move = FoeMove.of(entity);
        if (move == null || move.staggered()) {
            return;
        }
        if (!move.id().equals(FoeMove.BOW)) {
            // The body of a mob that stands still follows its head slowly; a blow goes where it points.
            entity.yBodyRot = Mth.approachDegrees(entity.yBodyRot, entity.getYRot(), TURN_PER_TICK);
        }
        ThreatArcs.notice(entity, move);
    }

    /** Last, and not if somebody has cancelled it: what is pushed here is popped after drawing. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderLivingEvent.Pre<?, ?> event) {
        FoeMove move = FoeMove.of(event.getEntity());
        if (leans(move, event)) {
            event.getPoseStack().pushPose();
            BodyLean.apply(event.getEntity(), move, event.getPartialTick(), event.getPoseStack());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPost(RenderLivingEvent.Post<?, ?> event) {
        FoeMove move = FoeMove.of(event.getEntity());
        if (leans(move, event)) {
            event.getPoseStack().popPose();
        }
        if (move != null && !event.getEntity().isInvisible()) {
            if (ServerConfig.newCore()) {
                BlowSigns.draw(event.getEntity(), move, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource());
            }
            FoeCues.draw(event.getEntity(), move, event.getRenderer().getModel(), event.getPartialTick(),
                    event.getPoseStack(), event.getMultiBufferSource());
        }
        SenseCues.draw(event.getEntity(), event.getRenderer().getModel(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource());
    }

    private static boolean leans(FoeMove move, RenderLivingEvent<?, ?> event) {
        return move != null && !move.id().equals(FoeMove.BOW) && !(event.getRenderer().getModel() instanceof PosesBlows);
    }
}
