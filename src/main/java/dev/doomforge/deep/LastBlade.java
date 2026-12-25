package dev.doomforge.deep;

import dev.doomforge.DoomForge;
import dev.doomforge.murk.Murk;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What the smith never finished. The item belongs to the gear; here it only reaches the hands of whoever wins. */
public final class LastBlade {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "last_blade");

    private LastBlade() {
    }

    /** Empty in a build without it. */
    public static Optional<Item> item() {
        return BuiltInRegistries.ITEM.getOptional(ID);
    }

    /** Settles what the ending owes this player: the blade, the first time they win. */
    static void pay(ServerPlayer player) {
        DeepDeeds deeds = DeepAttachments.of(player);
        if (!deeds.owed()) {
            return;
        }
        deeds.paid();
        if (deeds.victories() == 1) {
            item().ifPresent(item -> hand(player, new ItemStack(item)));
        }
        DeepAttachments.sync(player);
    }

    /** The game stopped, or they left, between the fall of the smith and the end. */
    static void settle(ServerPlayer player) {
        if (DeepAttachments.of(player).owed()) {
            pay(player);
            Murk.turnGolden(player.server);
        }
    }

    /** In their hand if it is free, in the pack if not, and at their feet for ever if that is full. */
    private static void hand(ServerPlayer player, ItemStack blade) {
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, blade);
        } else if (!player.getInventory().add(blade)) {
            ItemEntity dropped = player.drop(blade, false);
            if (dropped != null) {
                dropped.setUnlimitedLifetime();
                dropped.setNoPickUpDelay();
                dropped.setTarget(player.getUUID());
            }
        }
    }
}
