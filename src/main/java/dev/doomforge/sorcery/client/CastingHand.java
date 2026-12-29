package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.BodyClips;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.HandModel;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipPlayback.Sample;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.HandPose;
import dev.doomforge.anim.core.HandView;
import dev.doomforge.anim.core.Raise;
import dev.doomforge.config.ServerConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * Draws the hand that makes a spell's gesture in first person. It comes up from below the screen, and
 * whatever that hand was holding, or its bare arm, goes down meanwhile. The other hand is left alone.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class CastingHand {
    private static final float RISE_TICKS = 2.5F;
    /** Blocks below its place at which the hand is out of view. */
    private static final float BELOW = 0.75F;
    /** From here on the game's own hand is so low that it can be left out. */
    private static final float LOWERED = 0.95F;
    private static final Raise RAISE = new Raise(RISE_TICKS);
    /** The gesture in view. It outlives its clip when another one, like a hit, takes the clip's place. */
    private static Playing shown;
    /** With the new core: how that hand goes from one gesture to the next. */
    private static HandView view = new HandView();

    private CastingHand() {
    }

    private static Playing gesture(LocalPlayer player) {
        return player == null ? null : PlayerAnimations.gesture(player.getId()).orElse(null);
    }

    /** Moves on to the gesture being made; one that was cut short sinks instead of vanishing. */
    private static void follow(LocalPlayer player) {
        Playing current = gesture(player);
        if (current != null) {
            if (shown == null || shown.offHand() != current.offHand()) {
                view = new HandView(); // It comes in from out of view, with its pose from the first moment.
                view.play(current.clip(), 0, AnimClock.ticks());
            } else if (view.playing().orElse(null) != current.clip()) {
                view.play(current.clip(), BodyClips.blend(current.id()).ticks(current.clip().clip()), AnimClock.ticks());
            }
            shown = current;
        } else if (shown != null) {
            shown.clip().stop(AnimClock.ticks());
            if (player == null || shown.clip().finished(AnimClock.ticks())) {
                shown = null;
            }
        }
    }

    private static InteractionHand hand(Playing gesture) {
        return gesture.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    /** Last, so that a spell cast in this same tick counts. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        follow(mc.player);
        if (shown == null) {
            RAISE.drop();
            return;
        }
        // Minecraft lowers a hand that has just used an item and brings it back up by itself. Doing it on
        // every tick keeps it down for as long as the gesture lasts.
        mc.getEntityRenderDispatcher().getItemInHandRenderer().itemUsed(hand(shown));
    }

    /** Before the sword, which takes the event for itself. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        Playing gesture = shown;
        if (player == null || gesture == null) {
            return;
        }
        // Once the gesture has been cut short, what took its place may need this hand.
        if (gesture == gesture(player) && event.getHand() == hand(gesture) && event.getEquipProgress() > LOWERED) {
            event.setCanceled(true);
        }
        InteractionHand drawnFirst = aimsWithOffHand(player) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (event.getHand() != drawnFirst || player.isScoping() || player.isInvisible()) {
            return;
        }
        double now = AnimClock.ticks() + (double) event.getPartialTick();
        float height = RAISE.follow(shows(gesture, FpPart.RIGHT_ARM, now), now);
        if (height <= 0) {
            return;
        }
        boolean left = gesture.offHand() == (player.getMainArm() == HumanoidArm.RIGHT);
        draw(event, player, gesture, FpPart.RIGHT_ARM, left, height, now);
        boolean otherIsFree = !gesture.offHand() && player.getOffhandItem().isEmpty();
        // On its own height: only some gestures use it, and it leaves while the first hand stays.
        float otherHeight = Math.min(height, shows(gesture, FpPart.LEFT_ARM, now));
        if (otherIsFree && otherHeight > 0) {
            draw(event, player, gesture, FpPart.LEFT_ARM, !left, otherHeight, now);
        }
    }

    /** How much of an arm there is to see, 0 to 1. */
    private static float shows(Playing gesture, FpPart arm, double now) {
        if (!ServerConfig.newCore()) {
            return gesture.clip().sampleFirstPerson(arm, now).map(Sample::weight).orElse(0.0F);
        }
        // Its clip does not fade in: the hand was there with the one before. On the way out it does.
        return view.of(arm, now).share() * (gesture.clip().ending(now) ? gesture.clip().weight(now) : 1);
    }

    /** The off hand draws a bow: the only case in which Minecraft leaves the main hand out. */
    private static boolean aimsWithOffHand(LocalPlayer player) {
        return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND
                && (player.getUseItem().is(Items.BOW) || player.getUseItem().is(Items.CROSSBOW));
    }

    private static void draw(RenderHandEvent event, LocalPlayer player, Playing gesture, FpPart arm, boolean left,
            float height, double now) {
        ClipPlayback clip = gesture.clip();
        HandPose hand = ServerConfig.newCore() ? HandPose.at(view, arm, now) : HandPose.at(clip, arm, now);
        PoseStack poses = event.getPoseStack();
        poses.pushPose();
        float missing = 1 - height;
        poses.translate(left ? -0.38F : 0.38F, -0.4F - BELOW * missing * missing, -0.8F);
        HandModel.draw(poses, event.getMultiBufferSource(), event.getPackedLight(), player, hand, left);
        new HandLights(poses, event.getMultiBufferSource(), hand, left, clip.elapsedTicks(now), height)
                .draw(gesture.id());
        poses.popPose();
    }
}
