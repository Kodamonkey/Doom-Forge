package dev.doomforge.progress;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.progress.core.Ability;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Drinks of embers. What is left belongs to the player, not to the item: two flasks hold no more than one. */
public final class EmberFlaskItem extends Item {
    public EmberFlaskItem(Properties properties) {
        super(properties);
    }

    /** Drinks that fit in this player's flask. The only place that says so. */
    public static int capacity(Player player) {
        return ProgressConfig.flaskCharges() + (Abilities.has(player, Ability.DEEP_FLASK) ? 1 : 0);
    }

    public static int charges(Player player) {
        return ProgressAttachments.of(player).state().charges(capacity(player));
    }

    /** The caller syncs. */
    public static void refill(Player player) {
        ProgressAttachments.of(player).state().fillFlask(capacity(player));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean empty = charges(player) <= 0 && !player.hasInfiniteMaterials();
        if (empty || player.getHealth() >= player.getMaxHealth()) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.translatable(
                        empty ? "hint.doomforge.flask_empty" : "hint.doomforge.flask_not_needed"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return ProgressConfig.flaskTicks();
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player
                && (player.hasInfiniteMaterials() || ProgressAttachments.of(player).state().drink(capacity(player)))) {
            player.heal(ProgressConfig.flaskHeal());
            ProgressAttachments.sync(player);
            player.serverLevel().sendParticles(ProgressRegistry.EMBER.get(), player.getX(), player.getY(0.6), player.getZ(),
                    18, 0.25, 0.35, 0.25, 0.05);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE,
                    SoundSource.PLAYERS, 0.6F, 1.5F);
        }
        return stack;
    }

    /** A blow that gets through knocks it from the lips, and nothing is spent. Burning or falling does not. */
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0 && player.isUsingItem()
                && player.getUseItem().getItem() instanceof EmberFlaskItem
                && (event.getSource().getEntity() != null || event.getSource().getDirectEntity() != null)) {
            player.stopUsingItem();
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_HIT,
                    SoundSource.PLAYERS, 1.0F, 0.8F);
        }
    }

    /** Its charges change without the item changing: no bobbing. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.doomforge.ember_flask.effect", (int) ProgressConfig.flaskHeal() / 2)
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.doomforge.ember_flask.refill").withStyle(ChatFormatting.DARK_GRAY));
    }
}
