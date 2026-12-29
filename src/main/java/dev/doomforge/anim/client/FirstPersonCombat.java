package dev.doomforge.anim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.client.EdgeGlow;
import dev.doomforge.twinblades.client.BladeTrail;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * Draws the arm together with a combo weapon in first person, moved by the clip being played. The arm
 * shows even between hits, so that it does not pop in with each one.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class FirstPersonCombat {
    private static final float PIXEL = 1.0F / 16.0F;
    /** Where Minecraft holds an item in this view (ItemInHandRenderer.applyItemArmTransform). */
    private static final float HAND_X = 0.56F;
    private static final float HAND_Y = -0.52F;
    private static final float HAND_Z = -0.72F;

    /** Ticks the second blade goes behind the first one when it does the same. */
    private static final double DELAY = 0.75;

    /** The last clip that moved the weapon. A spell may take its place, and then it fades out here. */
    private static ClipPlayback last;
    /** The last gesture for which the weapon was held out to the hand that makes it. It outlives the gesture to go back. */
    private static ClipPlayback offered;

    private FirstPersonCombat() {
    }

    /** What moves the weapon at this moment, or null. A spell's gesture is made by its own hand and leaves the weapon alone. */
    private static WeaponMoves weapon(LocalPlayer player, double now) {
        return ServerConfig.newCore() ? OwnHands.weapon(player, now) : WeaponMoves.of(weaponClip(player), false);
    }

    private static ClipPlayback weaponClip(LocalPlayer player) {
        ClipPlayback playing = PlayerAnimations.get(player.getId())
                .filter(p -> !p.offHand() && !p.clip().clip().gesture())
                // The other hand casts in front of a raised guard, which stays up.
                .or(() -> PlayerAnimations.waiting(player.getId()).filter(p -> !p.offHand() && !p.clip().clip().gesture()))
                .map(PlayerAnimations.Playing::clip).orElse(null);
        if (playing != null) {
            if (last != null && playing != last && !last.finished(AnimClock.ticks())) {
                playing.takeFirstPerson(last, AnimClock.ticks()); // Also if it was on its way back after a spell.
            }
            last = playing;
        } else if (last != null) {
            last.stop(AnimClock.ticks());
            if (last.finished(AnimClock.ticks())) {
                last = null;
            }
        }
        return last;
    }

    /** What holds the weapon out to the other hand at this moment, or null: a gesture of that hand which moves the weapon too. */
    private static WeaponMoves offer(LocalPlayer player, double now) {
        return ServerConfig.newCore() ? OwnHands.offer(player, now) : WeaponMoves.of(offerClip(player), false);
    }

    private static ClipPlayback offerClip(LocalPlayer player) {
        ClipPlayback gesture = PlayerAnimations.gesture(player.getId()).filter(PlayerAnimations.Playing::offHand)
                .map(PlayerAnimations.Playing::clip).filter(c -> c.clip().firstPerson().containsKey(FpPart.ITEM)).orElse(null);
        if (gesture != null) {
            offered = gesture;
        } else if (offered != null) {
            offered.stop(AnimClock.ticks());
            if (offered.finished(AnimClock.ticks())) {
                offered = null;
            }
        }
        return offered;
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND || !ServerConfig.combat().enabled()
                || !CombatWeapons.isComboWeapon(event.getItemStack()) || player.isScoping()
                || player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            return;
        }
        event.setCanceled(true);
        double now = AnimClock.ticks() + (double) event.getPartialTick();
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        PoseStack poses = event.getPoseStack();
        poses.pushPose();
        // Around the hand, arm and all.
        poses.translate(side * HAND_X, HAND_Y, HAND_Z);
        apply(poses, offer(player, now), FpPart.ITEM, now, side);
        poses.translate(side * -HAND_X, -HAND_Y, -HAND_Z);
        drawArmed(event, player, event.getItemStack(), right, false, weapon(player, now), now, event.getSwingProgress(),
                event.getEquipProgress());
        poses.popPose();
    }

    /**
     * The second of two weapons, in the other hand.
     *
     * @param stack   what the first one holds
     * @param lowered how far Minecraft has the hand down, 0 to 1
     */
    public static void drawSecond(RenderHandEvent event, LocalPlayer player, ItemStack stack, float lowered) {
        WeaponMoves moves;
        double now;
        if (ServerConfig.newCore()) {
            now = OwnHands.ownTime(event.getPartialTick());
            moves = OwnHands.second(player, now);
        } else {
            ClipPlayback clip = weaponClip(player);
            // With a movement of its own it is where that says, neither before nor after.
            now = AnimClock.ticks() + (double) event.getPartialTick() - (clip != null && clip.clip().twoHanded() ? 0 : DELAY);
            moves = WeaponMoves.of(clip, true);
        }
        drawArmed(event, player, stack, player.getMainArm() == HumanoidArm.LEFT, true, moves, now, 0.0F, lowered);
    }

    /**
     * An arm that holds {@code stack}, moved by a clip.
     *
     * @param second  it is the other one of two weapons, which may have a movement of its own
     * @param lowered how far Minecraft has the hand down, 0 to 1
     */
    private static void drawArmed(RenderHandEvent event, LocalPlayer player, ItemStack stack, boolean right,
            boolean second, WeaponMoves moves, double now, float vanillaSwing, float lowered) {
        Minecraft mc = Minecraft.getInstance();
        int side = right ? 1 : -1;
        PoseStack poses = event.getPoseStack();
        poses.pushPose();
        // Vanilla's own swing still shows when no clip does: cutting grass, opening a door.
        float swing = moves == null ? vanillaSwing : 0.0F;
        float root = Mth.sqrt(swing);
        poses.translate(side * -0.4F * Mth.sin(root * Mth.PI), 0.2F * Mth.sin(root * Mth.TWO_PI),
                -0.2F * Mth.sin(swing * Mth.PI));
        // Minecraft lowers the hand for a weapon just drawn and for each point of wear, that is, on every
        // hit that lands. The clip has to stay in view, so it takes over as it fades in.
        float shown = moves == null ? 0.0F : moves.at(FpPart.RIGHT_ARM, now).share();
        poses.translate(side * HAND_X, HAND_Y + lowered * -0.6F * (1.0F - shown), HAND_Z);
        swingRotation(poses, side, swing);
        apply(poses, moves, FpPart.RIGHT_ARM, now, side);

        poses.pushPose();
        apply(poses, moves, FpPart.ITEM, now, side);
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, stack,
                right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                !right, poses, event.getMultiBufferSource(), event.getPackedLight());
        EdgeGlow.inOwnHand(player, stack, right, poses, event.getMultiBufferSource(), now);
        poses.popPose();

        if (!player.isInvisible()
                && mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            poses.pushPose();
            // Vanilla's bare arm (ItemInHandRenderer.renderPlayerArm), measured from the hand's anchor.
            poses.translate(side * 0.08F, -0.08F, 0.0F);
            poses.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
            poses.translate(side * -1.0F, 3.6F, 3.5F);
            poses.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
            poses.mulPose(Axis.XP.rotationDegrees(200.0F));
            poses.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
            poses.translate(side * 5.6F, 0.0F, 0.0F);
            if (right) {
                renderer.renderRightHand(poses, event.getMultiBufferSource(), event.getPackedLight(), player);
            } else {
                renderer.renderLeftHand(poses, event.getMultiBufferSource(), event.getPackedLight(), player);
            }
            poses.popPose();
        }
        poses.popPose();
        BladeTrail.inOwnHand(player, stack, right, second, moves, poses, event.getMultiBufferSource(), now);
    }

    /** Puts the pose where a weapon was at this moment, starting from that of the event. */
    public static void follow(PoseStack poses, WeaponMoves moves, boolean right, double now) {
        int side = right ? 1 : -1;
        poses.translate(side * HAND_X, HAND_Y, HAND_Z);
        apply(poses, moves, FpPart.RIGHT_ARM, now, side);
        apply(poses, moves, FpPart.ITEM, now, side);
    }

    /** The rotation of ItemInHandRenderer.applyItemArmAttackTransform; nothing at all when not swinging. */
    private static void swingRotation(PoseStack poses, int side, float swing) {
        float late = Mth.sin(swing * swing * Mth.PI);
        float early = Mth.sin(Mth.sqrt(swing) * Mth.PI);
        poses.mulPose(Axis.YP.rotationDegrees(side * (45.0F + late * -20.0F)));
        poses.mulPose(Axis.ZP.rotationDegrees(side * early * -20.0F));
        poses.mulPose(Axis.XP.rotationDegrees(early * -80.0F));
        poses.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
    }

    /** Clips are drawn for the right hand; the left one gets them in a mirror. */
    private static void apply(PoseStack poses, WeaponMoves moves, FpPart part, double now, int side) {
        if (moves == null) {
            return;
        }
        PartPose add = moves.at(part, now).add();
        poses.translate(side * add.offX() * PIXEL, add.offY() * PIXEL, add.offZ() * PIXEL);
        poses.mulPose(Axis.ZP.rotationDegrees(side * add.rotZ()));
        poses.mulPose(Axis.YP.rotationDegrees(side * add.rotY()));
        poses.mulPose(Axis.XP.rotationDegrees(add.rotX()));
    }
}
