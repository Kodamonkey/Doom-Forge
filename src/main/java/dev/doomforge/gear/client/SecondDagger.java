package dev.doomforge.gear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.FirstPersonCombat;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * The daggers are one item with two blades: this draws the second one in the other hand while that hand
 * is empty and not busy with a spell.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class SecondDagger {
    /** Ticks the second blade goes behind the first one when it does the same. */
    private static final double DELAY = 0.75;
    /** From here on the hand is so low that the dagger can be left out. */
    private static final float PUT_AWAY = 0.95F;
    /** What the main hand shows this frame and how far down it is; Minecraft draws that hand first. */
    private static ItemStack shownInMainHand = ItemStack.EMPTY;
    private static float mainHandLowered;

    private SecondDagger() {
    }

    private static boolean isPair(ItemStack mainHand, ItemStack offHand) {
        return (mainHand.is(GearItems.VESPERITE_DAGGERS) || mainHand.is(GearItems.VEILED_NEEDLE)) && offHand.isEmpty() && ServerConfig.combat().enabled();
    }

    /** Whether the second blade is seen in this player's other hand from outside. */
    public static boolean drawn(AbstractClientPlayer player) {
        return isPair(player.getMainHandItem(), player.getOffhandItem())
                && PlayerAnimations.gesture(player.getId()).filter(Playing::offHand).isEmpty();
    }

    /** Before the listener that takes over the main hand. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            shownInMainHand = event.getItemStack();
            mainHandLowered = event.getEquipProgress();
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        // A spell keeps this hand down for as long as its gesture lasts, and the dagger goes with it.
        float putAway = event.getEquipProgress();
        if (player == null || player.isScoping() || !isPair(shownInMainHand, event.getItemStack())
                || putAway > PUT_AWAY) {
            return;
        }
        event.setCanceled(true);
        PoseStack poses = event.getPoseStack();
        poses.pushPose();
        poses.translate(0, -0.6F * putAway, 0);
        ClipPlayback clip = FirstPersonCombat.weaponClip(player);
        // With a movement of its own it is where that says, neither before nor after.
        double behind = clip != null && clip.clip().twoHanded() ? 0 : DELAY;
        FirstPersonCombat.drawArmed(event, player, shownInMainHand, player.getMainArm() == HumanoidArm.LEFT, true, clip,
                AnimClock.ticks() + event.getPartialTick() - behind, 0.0F, mainHandLowered);
        poses.popPose();
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new InHand(renderer, event.getContext().getItemInHandRenderer()));
            }
        }
    }

    /** Seen from outside. */
    private static final class InHand extends ItemInHandLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        InHand(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer,
                ItemInHandRenderer items) {
            super(renderer, items);
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                float headPitch) {
            ItemStack daggers = player.getMainHandItem();
            if (drawn(player)) {
                boolean left = player.getMainArm() == HumanoidArm.RIGHT;
                renderArmWithItem(player, daggers, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                        : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left ? HumanoidArm.LEFT : HumanoidArm.RIGHT,
                        poses, buffer, light);
            }
        }
    }
}
