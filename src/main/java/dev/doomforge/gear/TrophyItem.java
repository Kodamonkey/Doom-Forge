package dev.doomforge.gear;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

/** A guardian's weapon. There is no recipe for it, and it says what it does. What it does is in the combat code. */
public final class TrophyItem extends SwordItem {
    public TrophyItem(Tier tier, Item.Properties properties) {
        super(tier, properties);
    }

    /** Lines of the tooltip: whose it was, and its gift in as many lines as the language file has. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".from").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        for (String line : Component.translatable(getDescriptionId() + ".gift").getString().split("\n")) {
            lines.add(Component.literal(line).withStyle(ChatFormatting.GOLD));
        }
    }
}
