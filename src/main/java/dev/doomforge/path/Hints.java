package dev.doomforge.path;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.lesson.Lessons;
import dev.doomforge.murk.MurkBreath;
import dev.doomforge.path.core.Hint;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.net.NoticePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * One piece of advice at the moment it is of use, once for each player and for ever. The client may choose not to show
 * them ({@code showHints}).
 */
public final class Hints {
    /** Time to look around before anybody tells them anything. */
    private static final int AT_FIRST = 100;

    private Hints() {
    }

    public static void give(ServerPlayer player, Hint hint) {
        PlayerPath path = PlayerPath.of(player);
        if (path.told().contains(hint) || Lessons.in(player)) {
            return;
        }
        player.setData(PlayerPath.DATA, path.with(hint));
        NoticePayload.send(player, NoticePayload.Kind.HINT, Component.translatable("hint.doomforge." + hint.id()),
                Component.translatable("hint.doomforge." + hint.id() + ".about", keys(hint)));
    }

    /** As the player has them set: their own client writes the names. */
    private static Object[] keys(Hint hint) {
        return switch (hint) {
            case MAP -> new Object[] {key("key.doomforge.map")};
            case FORMS -> new Object[] {key("key.use"), key("key.attack")};
            case SWORD -> new Object[] {key("key.attack"), key("key.use")};
            case DASH -> new Object[] {key("key.doomforge.dash")};
            case CRITICAL -> new Object[] {key("key.attack")};
            case ROAD, GUIDE -> new Object[] {key("key.doomforge.tree")};
            case FLASK -> new Object[] {key("key.use")};
            case MURK -> new Object[0];
        };
    }

    private static Component key(String name) {
        return Component.keybind(name);
    }

    /** Now and then. */
    static void look(ServerPlayer player) {
        if (player.tickCount < AT_FIRST || !player.isAlive() || player.isCreative() || player.isSpectator()
                || PlayerPath.of(player).told().size() == Hint.values().length) {
            return;
        }
        give(player, Hint.GUIDE);
        ItemStack held = player.getMainHandItem();
        if (ServerConfig.combat().enabled() && CombatWeapons.isComboWeapon(held)) {
            give(player, Hint.SWORD);
            if (player.getData(CombatAttachments.STREAK) >= GuardConfig.critical(CombatWeapons.kind(held)).streakHits()) {
                give(player, Hint.CRITICAL);
            }
        }
        if (player.getHealth() <= player.getMaxHealth() / 2 && EmberFlaskItem.charges(player) > 0
                && player.getInventory().contains(s -> s.is(ProgressRegistry.EMBER_FLASK.get()))) {
            give(player, Hint.FLASK);
        }
        if (MurkBreath.isLosing(player)) {
            give(player, Hint.MURK);
        }
        if (!ProgressAttachments.of(player).forges().isEmpty()) {
            give(player, Hint.ROAD);
        }
    }

    static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0 && player.isAlive()
                && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player) {
            give(player, Hint.DASH);
        }
    }
}
