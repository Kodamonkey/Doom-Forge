package dev.doomforge.progress;

import dev.doomforge.progress.net.NoticePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The flask and the guide ember, which a player never loses for good. */
public final class Keepsakes {
    private Keepsakes() {
    }

    /** The first time in a world, also in one played before this existed. */
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerProgress progress = ProgressAttachments.of(player);
        if (!progress.guided()) {
            progress.setGuided();
            give(player, ProgressRegistry.GUIDE_EMBER.get());
            NoticePayload.send(player, NoticePayload.Kind.PATH, Component.translatable("notice.doomforge.awake"),
                    Component.translatable("notice.doomforge.awake.detail"));
        } else if (progress.forges().isEmpty()) {
            // Without a forge there is nowhere to get another, and nothing else shows the way.
            give(player, ProgressRegistry.GUIDE_EMBER.get());
        }
        // Always: a client starts from nothing, and an attachment nobody has touched is not sent.
        ProgressAttachments.sync(player);
    }

    /** Both, to whoever does not carry them. At every rest. */
    static void give(ServerPlayer player) {
        give(player, ProgressRegistry.EMBER_FLASK.get());
        give(player, ProgressRegistry.GUIDE_EMBER.get());
    }

    private static void give(ServerPlayer player, Item item) {
        if (find(player.getInventory(), item) < 0 && !player.containerMenu.getCarried().is(item)) {
            player.getInventory().placeItemBackInInventory(new ItemStack(item));
        }
    }

    /** After everybody who could stop the death, and before the inventory falls. */
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) || player.isSpectator()) {
            return;
        }
        ProgressAttachments.of(player).carry(take(player.getInventory(), ProgressRegistry.EMBER_FLASK.get()),
                take(player.getInventory(), ProgressRegistry.GUIDE_EMBER.get()));
    }

    /** Back from death: each to its slot, and the flask full, for the fire they come back to is the one that fills it. */
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerProgress progress = ProgressAttachments.of(player);
        put(player, progress.flaskSlot(), ProgressRegistry.EMBER_FLASK.get());
        put(player, progress.guideSlot(), ProgressRegistry.GUIDE_EMBER.get());
        progress.clearCarried();
        EmberFlaskItem.refill(player);
    }

    private static void put(ServerPlayer player, int slot, Item item) {
        Inventory inventory = player.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize()) {
            return;
        }
        if (inventory.getItem(slot).isEmpty()) {
            inventory.setItem(slot, new ItemStack(item));
        } else {
            inventory.add(new ItemStack(item));
        }
    }

    /** Takes every one of them and says where the first was, or -1. */
    private static int take(Inventory inventory, Item item) {
        int first = find(inventory, item);
        for (int slot = first; slot >= 0; slot = find(inventory, item)) {
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        return first;
    }

    private static int find(Inventory inventory, Item item) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(item)) {
                return slot;
            }
        }
        return -1;
    }
}
