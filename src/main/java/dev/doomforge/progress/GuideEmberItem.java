package dev.doomforge.progress;

import dev.doomforge.candle.CandleSoldier;
import dev.doomforge.path.Hints;
import dev.doomforge.path.core.Hint;
import dev.doomforge.progress.net.SparkPayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** An ember that does not cool: it throws a spark towards what comes next. Where that is, {@link Progress#guide} says. */
public final class GuideEmberItem extends Item {
    /** This near there is nothing left to point at, and the mark goes away. */
    public static final int ARRIVED = 28;
    private static final int COOLDOWN_TICKS = 40;

    public GuideEmberItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            throwSpark(serverPlayer);
            CandleSoldier.emberUsed(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Where it points may take a moment to know. */
    private static void throwSpark(ServerPlayer player) {
        Progress.guide().ask(player, answer -> point(player, answer));
    }

    private static void point(ServerPlayer player, GuideTargets.Answer answer) {
        GlobalPos target = answer.target();
        // Its height is rarely known before getting there, so it does not count.
        long blocks = target == null ? 0 : Math.round(Math.hypot(target.pos().getX() + 0.5 - player.getX(),
                target.pos().getZ() + 0.5 - player.getZ()));
        boolean elsewhere = target != null && target.dimension() != player.level().dimension();
        boolean here = target != null && !elsewhere && blocks <= ARRIVED;
        ProgressAttachments.of(player).setLastSpark(here ? null : target);
        ProgressAttachments.sync(player);
        if (target == null || elsewhere) {
            player.displayClientMessage(target == null ? answer.text()
                    : Component.translatable("guide.doomforge.elsewhere", answer.text()), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.PLAYERS, 0.4F, 1.4F);
            return;
        }
        player.displayClientMessage((here ? Component.translatable("guide.doomforge.here", answer.text())
                : Component.translatable("guide.doomforge.distance", answer.text(), blocks)).withStyle(ChatFormatting.GOLD), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.5F, 1.6F);
        PacketDistributor.sendToPlayer(player, new SparkPayload(target.pos()));
        if (!here) {
            Hints.give(player, Hint.MAP);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.doomforge.guide_ember.effect").withStyle(ChatFormatting.GRAY));
    }
}
