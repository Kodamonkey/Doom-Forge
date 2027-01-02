package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.core.BodyTop;
import dev.doomforge.anim.core.HalfMix;
import dev.doomforge.mobility.LowBody;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * With the new core the name of a player goes up and down with the head that is drawn. Minecraft puts it over the box, which
 * is low from the first tick of a slide to the last, while the body takes its time.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class NameHeight {
    /** Of a pixel of the model, as Minecraft draws a player. */
    private static final double PIXEL = 0.9375 / 16;
    /** A step or a lean is not worth following. */
    private static final double DOWN = 3;
    private static double moved;

    private NameHeight() {
    }

    @SubscribeEvent
    public static void onName(RenderNameTagEvent event) {
        moved = 0;
        HalfMix mix = PlayerAnimations.mix(event.getEntity().getId()).orElse(null);
        if (mix == null || !(event.getEntity() instanceof AbstractClientPlayer player) || BodyMotion.hasItsOwnWay(player, player.getSwimAmount(event.getPartialTick()))) {
            return;
        }
        double now = AnimClock.ticks() + (double) event.getPartialTick();
        double sunk = Math.max(0, BodyTop.sunk(mix, now, PlayerAnimations.walk(player, event.getPartialTick())) - DOWN);
        Vec3 over = player.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, player.getViewYRot(event.getPartialTick()));
        if (over == null || sunk == 0 && !LowBody.is(player)) {
            return;
        }
        moved = player.getDimensions(player.getPose()).height() - sunk * PIXEL * player.getScale() - over.y;
        event.getPoseStack().translate(0, moved, 0);
    }

    /** Always after the name: what is drawn next has nothing to do with it. */
    @SubscribeEvent
    public static void onRendered(RenderLivingEvent.Post<?, ?> event) {
        if (moved != 0) {
            event.getPoseStack().translate(0, -moved, 0);
            moved = 0;
        }
    }
}
